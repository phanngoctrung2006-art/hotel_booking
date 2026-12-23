package com.hotel.booking.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.booking.dto.BookingResponse;
import com.hotel.booking.enums.BookingStatus;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.common.ApiError;
import com.hotel.common.Identity.Actor;
import com.hotel.common.enums.ErrorMessage;
import com.hotel.common.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApproveBookingService {
    private final BookingQueryService query;
    private final BookingRepository repository;
    private final BookingRecoveryService recovery;

    public BookingResponse approve(Actor actor, long id) {
        actor.require(UserRole.STAFF);
        var booking = query.authorized(actor, id);
        if (booking.hotelId() != actor.hotelId()) throw ApiError.missing();
        if (booking.status() == BookingStatus.CONFIRMED) return query.view(booking);
        if (booking.status() == BookingStatus.AWAITING_APPROVAL) {
            recovery.transition(id, BookingStatus.AWAITING_APPROVAL, BookingStatus.APPROVAL_PENDING,
                () -> repository.requestApproval(id));
        }
        var current = query.authorized(actor, id);
        if (current.status() == BookingStatus.CONFIRMED) return query.view(current);
        if (current.status() != BookingStatus.APPROVAL_PENDING)
            throw new ApiError(409, ErrorMessage.BOOKING_NOT_APPROVABLE);
        recovery.advance(id);
        var result = query.detail(actor, id);
        log.info("Staff approval processed bookingId={} staffId={} hotelId={} status={}", id, actor.id(), actor.hotelId(), result.status());
        return result;
    }
}
