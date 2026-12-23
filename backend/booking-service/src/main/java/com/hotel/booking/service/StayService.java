package com.hotel.booking.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.enums.UserRole;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.booking.enums.BookingStatus;

import com.hotel.common.*;
import java.time.*;
import java.util.*;
import com.hotel.booking.entity.BookingRecord;
import com.hotel.booking.entity.StayRecord;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;
import com.hotel.booking.dto.*;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.StayRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;

@Service
@Slf4j
public class StayService {
    private static final int COMPLETION_BATCH_SIZE = 100;
    private final BookingQueryService bookingQueryService;
    private final BookingRecoveryService bookingRecoveryService;
    private final BookingRepository repository;
    private final StayRepository stayRepository;
    private final TransactionTemplate tx;
    private long completionCursor;

    public StayService(BookingQueryService bookingQueryService, BookingRecoveryService bookingRecoveryService, BookingRepository repository, StayRepository stayRepository, TransactionTemplate tx) {
        this.bookingQueryService = bookingQueryService;
        this.bookingRecoveryService = bookingRecoveryService;
        this.repository = repository;
        this.stayRepository = stayRepository;
        this.tx = tx;
    }

    public BookingResponse stay(Actor actor, long id, StayRequest input) {

        actor.require(UserRole.STAFF);
        bookingQueryService.authorized(actor,id);
        long roomId = input.roomId();
        tx.executeWithoutResult(unused -> {
            var current=repository.lockBooking(id);
            if (!Set.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN).contains(current.status()))
                throw new ApiError(409, ErrorMessage.INVALID_STAY_STATUS);
            var allocation = bookingQueryService.map(current.allocation());
            var assigned = assignedRoomIds(allocation);
            if (!assigned.contains(roomId)) throw ApiError.missing();
            switch(input.action()) {
                case CHECK_IN -> {
                    if(current.checkInAt().isAfter(Instant.now())) throw new ApiError(409, ErrorMessage.CHECK_IN_TOO_EARLY);
                    stayRepository.recordCheckIn(id, roomId);
                    if(repository.markCheckedIn(id)==1)
                        bookingRecoveryService.recordHistory(id,BookingStatus.CONFIRMED,BookingStatus.CHECKED_IN);
                }
                case CHECK_OUT -> {
                    if(stayRepository.recordCheckOut(id, roomId)==0) throw new ApiError(409, ErrorMessage.CHECK_IN_REQUIRED);
                    completeIfReady(current, allocation, assigned, Instant.now());
                }
                default -> throw ApiError.invalid(ErrorMessage.INVALID_STAY_ACTION);
            }
        });
        log.info("Stay action completed bookingId={} roomId={} staffId={} action={}", id, roomId, actor.id(), input.action());
        return bookingQueryService.view(bookingQueryService.row(id));
    }

    public void reconcileCompletedStays() {
        // By local midnight after checkout, the checkout date can be at most today's UTC date.
        var date = LocalDate.now(ZoneOffset.UTC);
        var ids = repository.findStayCompletionCandidates(date, completionCursor, PageRequest.of(0, COMPLETION_BATCH_SIZE));
        for (long id : ids) {
            try {
                tx.executeWithoutResult(unused -> {
                    var current = repository.lockBooking(id);
                    if (current == null || current.status() != BookingStatus.CHECKED_IN || current.allocation() == null) return;
                    var allocation = bookingQueryService.map(current.allocation());
                    completeIfReady(current, allocation, assignedRoomIds(allocation), Instant.now());
                });
            } catch (RuntimeException failure) {
                log.warn("Could not settle checkout for booking {}: {}", id, failure.getClass().getSimpleName());
            }
        }
        // Continue past pending or malformed rows; wrap so rows changing later are revisited.
        completionCursor = ids.size() < COMPLETION_BATCH_SIZE ? 0 : ids.get(ids.size() - 1);
    }

    private void completeIfReady(BookingRecord current, Map<String, Object> allocation,
            Set<Long> assigned, Instant now) {
        if (assigned.isEmpty()) return;
        var stays = stayRepository.findByBookingIdOrderByRoomIdAsc(current.id());
        if (stays.isEmpty() || stays.stream().anyMatch(stay ->
                !assigned.contains(stay.getRoomId()) || stay.getActualCheckIn() == null || stay.getActualCheckOut() == null)) return;

        int updated;
        if (stays.size() == assigned.size()) {
            updated = repository.markCompleted(current.id());
        } else {
            if (!(allocation.get("timeZone") instanceof String timeZone)) return;
            // No checkout hour is configured. Keep the entire scheduled checkout day open in hotel time.
            Instant cutoff = current.checkOut().plusDays(1).atStartOfDay(ZoneId.of(timeZone)).toInstant();
            if (now.isBefore(cutoff)) return;
            Instant lastCheckout = stays.stream().map(StayRecord::getActualCheckOut)
                .max(Instant::compareTo).orElseThrow();
            updated = repository.markCompletedAt(current.id(), lastCheckout.isAfter(cutoff) ? lastCheckout : cutoff);
        }
        if (updated == 1) bookingRecoveryService.recordHistory(current.id(), BookingStatus.CHECKED_IN, BookingStatus.COMPLETED);
    }

    private static Set<Long> assignedRoomIds(Map<String, Object> allocation) {
        if (!(allocation.get("rooms") instanceof List<?> rooms)) return Set.of();
        Set<Long> ids = new HashSet<>();
        for (Object room : rooms) {
            if (!(room instanceof Map<?, ?> data) || !(data.get("roomId") instanceof Number id) || !ids.add(id.longValue()))
                return Set.of();
        }
        return ids;
    }
}
