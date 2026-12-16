package com.hotel.booking.service;

import com.hotel.booking.mapper.BookingMapper;
import com.hotel.common.enums.UserRole;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.booking.enums.BookingStatus;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.hotel.common.*;
import java.time.*;
import java.util.*;
import com.hotel.booking.client.RoomClient;
import com.hotel.booking.dto.BookingOutcome;
import com.hotel.booking.entity.BookingRecord;
import com.hotel.booking.dto.*;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.StayRepository;
import com.hotel.booking.repository.BookingHistoryRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import com.hotel.common.dto.AllocatedRoom;
import com.hotel.common.dto.AllocationResponse;
import com.hotel.common.dto.PageResponse;
import java.math.BigDecimal;
import org.springframework.data.domain.PageRequest;

@Service
public class BookingQueryService {
    private final BookingRepository repository;
    private final StayRepository stayRepository;
    private final BookingHistoryRepository bookingHistoryRepository;
    private final ObjectMapper json;
    private final BookingMapper mapper;

    public BookingQueryService(BookingRepository repository, StayRepository stayRepository, BookingHistoryRepository bookingHistoryRepository, ObjectMapper json, BookingMapper mapper) {
        this.repository = repository;
        this.stayRepository = stayRepository;
        this.bookingHistoryRepository = bookingHistoryRepository;
        this.json = json;
        this.mapper = mapper;
    }

    public PageResponse<BookingResponse> list(Actor actor, int page, int size, String status) {

        if(page<0||page>10000||size<1||size>50) throw ApiError.invalid(ErrorMessage.INVALID_BOOKING_FILTER);
        Long userId = Set.of(UserRole.ADMIN, UserRole.STAFF).contains(actor.role()) ? null : actor.id();
        Long hotelId = UserRole.STAFF.equals(actor.role()) ? actor.hotelId() : null;
        BookingStatus filter = status.isEmpty() ? null : Arrays.stream(BookingStatus.values())
            .filter(value -> value.name().equals(status) || value.label().equals(status))
            .findFirst().orElseThrow(() -> ApiError.invalid(ErrorMessage.INVALID_BOOKING_FILTER));
        long total = repository.countBookings(filter, userId, hotelId);
        var rows = repository.listBookings(filter, userId, hotelId, PageRequest.of(page, size));
        return new PageResponse<>(rows.stream().map(row -> response(row, false)).toList(), total);
    }

    public BookingResponse detail(Actor actor, long id) {
        return view(authorized(actor,id));
    }

    BookingRecord authorized(Actor actor,long id) {
        var data=row(id);
        boolean visible = switch (actor.role()) {
            case ADMIN -> true;
            case STAFF -> data.hotelId() == actor.hotelId();
            case CUSTOMER -> data.userId() == actor.id();
        };
        if (!visible) throw ApiError.missing();
        return data;
    }

    BookingRecord row(long id) {
        return repository.findById(id).orElseThrow(ApiError::missing);
    }

    BookingResponse view(BookingRecord data) {
        return response(data, true);
    }

    BookingFailure failure(String value) {
        return json.readValue(value, BookingFailure.class);
    }

    private BookingResponse response(BookingRecord data, boolean detail) {
        var allocation = data.allocation() == null ? null :
            json.readValue(data.allocation(), AllocationResponse.class);
        var rooms = allocation == null ? null : allocation.rooms();
        var total = rooms == null ? null : rooms.stream().map(AllocatedRoom::subtotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        var deadline = data.cancelDeadline();
        boolean canCancel = data.status() == BookingStatus.CONFIRMED && deadline != null && !deadline.isBefore(Instant.now());
        var stays = detail ? stayRepository.findByBookingIdOrderByRoomIdAsc(data.id()).stream()
            .map(row -> mapper.stay(row.getRoomId(), row.getActualCheckIn(), row.getActualCheckOut())).toList() : null;
        var history = detail ? bookingHistoryRepository.findByBookingIdOrderByIdAsc(data.id()).stream()
            .map(row -> mapper.history(row.getStatus(), row.getOccurredAt())).toList() : null;
        return new BookingResponse(data.id(), data.hotelId(), data.checkIn(), data.checkOut(), data.status().label(), data.customerName() == null ? data.email() : data.customerName(),
            data.status() == BookingStatus.AWAITING_APPROVAL ? data.deadline() : null,
            allocation == null ? null : allocation.hotelName(), total, allocation == null ? null : allocation.currency(),
            detail ? canCancel : null, detail ? deadline : null, detail ? data.checkInAt() : null,
            detail ? allocation : null, detail && data.failure() != null ? failure(data.failure()) : null,
            stays, history, detail ? json.readValue(data.request(), CreateBookingRequest.class) : null);
    }

    Map<String,Object> map(String value) {
        try{return json.readValue(value,new TypeReference<LinkedHashMap<String,Object>>(){});}
        catch(Exception e){throw new IllegalStateException(e);}
    }
}
