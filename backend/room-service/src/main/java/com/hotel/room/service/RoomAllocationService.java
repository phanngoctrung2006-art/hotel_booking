package com.hotel.room.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.dto.AllocationResponse;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.enums.AllocationState;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.hotel.common.ApiError;
import com.hotel.common.Identity;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import com.hotel.room.dto.*;
import com.hotel.room.repository.RoomTypeRepository;
import com.hotel.room.repository.RoomRepository;
import com.hotel.room.repository.RoomAllocationRepository;
import org.springframework.stereotype.Service;
import com.hotel.room.entity.Stay;
import com.hotel.room.entity.Allocation;
import com.hotel.room.entity.RoomNight;
import com.hotel.room.entity.AllocationChange;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Isolation;
import com.hotel.room.security.RoomAccessPolicy;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomAllocationService {
    private final RoomAccessPolicy roomAccessPolicy;
    private final RoomSearchService roomSearchService;
    private final RoomTypeRepository repository;
    private final RoomRepository rooms;
    private final RoomAllocationRepository roomAllocationRepository;
    private final ObjectMapper json;

    private final EntityManager entityManager;

    @Transactional
    public AllocationResponse hold(long id, HoldRoomsRequest request) {

        var stay = new Stay(request.checkIn(), request.checkOut());
        if (request.slots() == null || request.slots().isEmpty() || request.slots().size() > 20 || request.deadline() == null)
            throw ApiError.invalid(ErrorMessage.INVALID_ROOM_HOLD);
        var hotel = roomAccessPolicy.lockHotel(request.hotelId());
        roomAllocationRepository.openAllocation(id, request.hotelId());
        var previous = row(id);
        if (previous.state() != AllocationState.OPEN) {
            if (previous.payloadHash() != null && !hash(request).equals(previous.payloadHash()))
                throw new ApiError(409, ErrorMessage.ALLOCATION_CONFLICT);
            return json.convertValue(describe(previous), AllocationResponse.class);
        }
        Instant now = Instant.now();
        if (!request.deadline().isAfter(now)) {
            roomAllocationRepository.expireAllocation(id);
            return json.convertValue(Map.of("state", AllocationState.EXPIRED), AllocationResponse.class);
        }

        expireHotel(request.hotelId());
        Map<Long, List<AllocationSlotRequest>> byType = new TreeMap<>();
        Set<String> slotIds = new HashSet<>();
        for (var slot : request.slots()) {
            if (slot.slotId() == null || slot.slotId().isBlank() || !slotIds.add(slot.slotId()) || slot.guests() < 1)
                throw ApiError.invalid(ErrorMessage.INVALID_ALLOCATION_SLOT);
            byType.computeIfAbsent(slot.roomTypeId(), unused -> new ArrayList<>()).add(slot);
        }
        List<Map<String,Object>> rooms = new ArrayList<>();
        List<Map<String,Object>> shortages = new ArrayList<>();
        for (var group : byType.entrySet()) {
            var type = repository.findByIdAndHotelId(group.getKey(), request.hotelId())
                .orElseThrow(() -> ApiError.invalid(ErrorMessage.ROOM_TYPE_HOTEL_MISMATCH));
            if (group.getValue().stream().anyMatch(slot -> slot.guests() > type.getCapacity()))
                throw ApiError.invalid(ErrorMessage.ROOM_CAPACITY_EXCEEDED);
            var available = roomSearchService.candidates(group.getKey(), stay);
            if (available.size() < group.getValue().size()) {
                shortages.add(Map.of("roomTypeId", group.getKey(), "name", type.getName(), "requested", group.getValue().size(), "available",available.size()));
                continue;
            }
            for (int index=0; index<group.getValue().size(); index++) {
                var slot = group.getValue().get(index);
                var room = available.get(index);
                rooms.add(Map.of("slotId",slot.slotId(),"roomId",room.id(),"number",room.number(),
                    "roomTypeId", group.getKey(),"type",type.getName(),"subtotal",room.total()));
            }
        }
        if (!shortages.isEmpty()) {
            log.warn("Room hold rejected bookingId={} hotelId={} shortageTypes={}", id, request.hotelId(), shortages.size());
            throw new ApiError(409, ErrorMessage.INSUFFICIENT_ROOMS, shortages);
        }
        Instant expires = request.deadline();
        var result = Map.of("rooms",rooms,"hotelName",hotel.getName(),"timeZone",hotel.getTimeZone(),"expiresAt",expires.toString(),"currency","VND");
        roomAllocationRepository.saveHold(expires, serialize(result), hash(request), id);
        for (var room : rooms) {
            for (LocalDate day = stay.checkIn(); day.isBefore(stay.checkOut()); day = day.plusDays(1))
                entityManager.persist(new RoomNight(((Number) room.get("roomId")).longValue(), day, id));
        }
        CommitLog.afterCommit(() -> log.info("Rooms reserved bookingId={} hotelId={} roomCount={}", id, request.hotelId(), rooms.size()));
        return json.convertValue(describe(row(id)), AllocationResponse.class);
    }

    @Transactional
    public AllocationResponse status(long id) {

        Long hotel = roomAllocationRepository.findAllocationHotel(id);
        if (hotel != null) {
            roomAccessPolicy.lockHotel(hotel);
            expireHotel(hotel);
        }
        return json.convertValue(describe(row(id)), AllocationResponse.class);
    }

    @Transactional
    public AllocationResponse confirm(long id) {
        Long hotel = roomAllocationRepository.findAllocationHotel(id);
        if (hotel != null) {
            roomAccessPolicy.lockHotel(hotel);
            expireHotel(hotel);
            roomAllocationRepository.confirmAllocation(id, Instant.now());
        }
        var result = json.convertValue(describe(row(id)), AllocationResponse.class);
        CommitLog.afterCommit(() -> log.info("Room allocation confirmation processed bookingId={} hotelId={} state={}", id, hotel, result.state()));
        return result;
    }

    @Transactional
    public AllocationResponse release(long id) {
        Long hotel = roomAllocationRepository.findAllocationHotel(id);
        if (hotel != null) roomAccessPolicy.lockHotel(hotel);
        roomAllocationRepository.markReleased(id);
        roomAllocationRepository.releaseNights(id);
        CommitLog.afterCommit(() -> log.info("Room allocation released bookingId={} hotelId={}", id, hotel));
        return json.convertValue(Map.of("state",AllocationState.RELEASED), AllocationResponse.class);
    }

    // The first read resolves the hotel before taking its lock. Read committed avoids
    // reusing a pre-lock MySQL snapshot for inventory and idempotency checks.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AllocationResponse change(long id, ChangeAllocationRequest change) {

        var stay=new Stay(change.checkIn(),change.checkOut());
        Long hotel = roomAllocationRepository.findAllocationHotel(id);
        if (hotel == null) throw ApiError.missing();
        var hotelData=roomAccessPolicy.lockHotel(hotel);
        expireHotel(hotel);
        var current=row(id);
        if(current.state() != AllocationState.BOOKED) throw new ApiError(409, ErrorMessage.ALLOCATION_NOT_BOOKED);
        var next=describe(current);
        if(change.changeId()==null||change.changeId().isBlank()) throw ApiError.invalid(ErrorMessage.CHANGE_ID_REQUIRED);
        var seen=roomAllocationRepository.findAppliedChange(id, change.changeId());
        if (seen.isPresent()) return json.convertValue(describe(AllocationState.BOOKED, seen.get()), AllocationResponse.class);
        if(!stay.checkIn().atTime(14,0).atZone(ZoneId.of(hotelData.getTimeZone())).toInstant().isAfter(Instant.now()))
            throw ApiError.invalid(ErrorMessage.INVALID_NEW_CHECK_IN);
        // Check all changes under the hotel lock before touching the existing room nights.
        long requestedNights = ChronoUnit.DAYS.between(stay.checkIn(), stay.checkOut());
        var newRooms=new ArrayList<Map<String,Object>>();
        for(Object item:(List<?>)next.get("rooms")) {
            var room=json.convertValue(item,new TypeReference<LinkedHashMap<String,Object>>() {});
            long roomId=((Number)room.get("roomId")).longValue();
            if (!rooms.existsByIdAndActiveTrue(roomId)
                    && roomAllocationRepository.countOwnedNights(id, roomId, stay.checkIn(), stay.checkOut()) != requestedNights)
                throw new ApiError(409, ErrorMessage.CHANGE_UNAVAILABLE);
            long busy=roomAllocationRepository.countConflictingNights(roomId, stay.checkIn(), stay.checkOut(), id);
            if(busy>0) throw new ApiError(409, ErrorMessage.CHANGE_UNAVAILABLE);
            BigDecimal price=roomAllocationRepository.calculatePrice(roomId, stay.checkIn(), stay.checkOut(), requestedNights);
            room.put("subtotal",price);
            newRooms.add(room);
        }
        // Persist new keys rather than merging them: never overwrite another booking.
        roomAllocationRepository.releaseNights(id);
        for (var room : newRooms) {
            long roomId = ((Number) room.get("roomId")).longValue();
            for (LocalDate day = stay.checkIn(); day.isBefore(stay.checkOut()); day = day.plusDays(1)) {
                entityManager.persist(new RoomNight(roomId, day, id));
            }
        }
        next.put("rooms",newRooms);
        next.put("changeId",change.changeId());
        entityManager.persist(new AllocationChange(id, change.changeId(), serialize(next)));
        roomAllocationRepository.saveAllocationResult(serialize(next), id);
        CommitLog.afterCommit(() -> log.info("Room allocation dates changed bookingId={} hotelId={} roomCount={}", id, hotel, newRooms.size()));
        return json.convertValue(next, AllocationResponse.class);
    }

    @Transactional
    public void expire() {
        var hotels = roomAllocationRepository.findHotelsWithExpiredHolds(Instant.now());
        if (!hotels.isEmpty()) CommitLog.afterCommit(() -> log.info("Expired room holds processed hotels={}", hotels.size()));
        for (long hotel : hotels) {
            roomAccessPolicy.lockHotel(hotel);
            expireHotel(hotel);
        }
    }

    void expireHotel(long hotel) {
        roomAllocationRepository.expireHotelAllocations(hotel, Instant.now());
        roomAllocationRepository.removeExpiredNights(hotel);
    }

    private Allocation row(long id) {
        return roomAllocationRepository.lockAllocation(id).orElseThrow(ApiError::missing);
    }

    private Map<String,Object> describe(Allocation row) {
        return describe(row.state(), row.result());
    }

    private Map<String,Object> describe(AllocationState state, String payload) {
        try {
            Map<String,Object> result = payload == null ? new LinkedHashMap<>() :
                json.readValue(payload, new TypeReference<LinkedHashMap<String,Object>>() {});
            result.put("state", state);
            return result;
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    String serialize(Object value) {
        try { return json.writeValueAsString(value); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    String hash(Object value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(serialize(value).getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
}
