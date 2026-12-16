package com.hotel.booking.service;

import com.hotel.common.enums.UserRole;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.booking.enums.BookingStatus;

import com.hotel.common.*;
import java.util.*;
import com.hotel.booking.dto.BookingOutcome;
import com.hotel.booking.dto.BookingOutcome.Kind;
import org.springframework.transaction.support.TransactionTemplate;
import com.hotel.booking.dto.*;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;

@Service
public class CancelBookingService {
    private final BookingQueryService bookingQueryService;
    private final BookingRecoveryService bookingRecoveryService;
    private final BookingRepository repository;
    private final TransactionTemplate tx;

    public CancelBookingService(BookingQueryService bookingQueryService, BookingRecoveryService bookingRecoveryService, BookingRepository repository, TransactionTemplate tx) {
        this.bookingQueryService = bookingQueryService;
        this.bookingRecoveryService = bookingRecoveryService;
        this.repository = repository;
        this.tx = tx;
    }

    public BookingOutcome cancel(Actor actor, long id) {

        actor.require(UserRole.CUSTOMER);
        tx.executeWithoutResult(unused -> {
            // A current locking read sees another cancellation accepted while this call waited.
            var current = repository.lockBooking(id);
            if (current == null || current.userId() != actor.id()) throw ApiError.missing();
            BookingStatus status = current.status();
            if (Set.of(BookingStatus.CANCEL_PENDING, BookingStatus.CANCELLED).contains(status)) return;
            if (!BookingStatus.CONFIRMED.equals(status)) throw new ApiError(409, ErrorMessage.BOOKING_NOT_CANCELLABLE);
            // With the status locked, the database-clock deadline is the only remaining condition.
            if (repository.requestCancellation(id) == 0)
                throw new ApiError(409, ErrorMessage.CANCELLATION_DEADLINE_PASSED);
            bookingRecoveryService.recordHistory(id, BookingStatus.CONFIRMED, BookingStatus.CANCEL_PENDING);
        });
        bookingRecoveryService.advance(id);
        var current=bookingQueryService.row(id);
        return new BookingOutcome(BookingStatus.CANCELLED.equals(current.status()) ? Kind.COMPLETE : Kind.PENDING, bookingQueryService.view(current));
    }
}
