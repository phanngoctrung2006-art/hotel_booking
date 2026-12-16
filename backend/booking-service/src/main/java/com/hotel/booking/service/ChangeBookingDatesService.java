package com.hotel.booking.service;

import com.hotel.common.enums.UserRole;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.booking.enums.BookingStatus;

import com.hotel.common.*;
import java.time.*;
import java.util.*;
import com.hotel.booking.dto.BookingOutcome;
import com.hotel.booking.dto.BookingOutcome.Kind;
import com.hotel.booking.dto.*;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import java.time.temporal.ChronoUnit;

@Service
public class ChangeBookingDatesService {
    private final BookingQueryService bookingQueryService;
    private final BookingRecoveryService bookingRecoveryService;
    private final BookingRepository repository;

    public ChangeBookingDatesService(BookingQueryService bookingQueryService, BookingRecoveryService bookingRecoveryService, BookingRepository repository) {
        this.bookingQueryService = bookingQueryService;
        this.bookingRecoveryService = bookingRecoveryService;
        this.repository = repository;
    }

    public BookingOutcome changeDates(Actor actor, long id, ChangeBookingDatesRequest dates) {

        actor.require(UserRole.CUSTOMER);
        var current=bookingQueryService.authorized(actor,id);
        if(dates.checkIn()==null||dates.checkOut()==null||!dates.checkOut().isAfter(dates.checkIn())
            ||ChronoUnit.DAYS.between(dates.checkIn(),dates.checkOut())>30) throw ApiError.invalid(ErrorMessage.INVALID_NEW_STAY_DATES);
        if(BookingStatus.CONFIRMED.equals(current.status())) {
            if(current.checkIn().toString().equals(dates.checkIn().toString())&&current.checkOut().toString().equals(dates.checkOut().toString()))
                return new BookingOutcome(Kind.COMPLETE, bookingQueryService.view(current));
            int changed=bookingRecoveryService.transition(id,BookingStatus.CONFIRMED,BookingStatus.CHANGE_PENDING,()->repository.requestChange(bookingRecoveryService.write(Map.of("changeId",UUID.randomUUID().toString(),"checkIn",dates.checkIn().toString(),"checkOut",dates.checkOut().toString())), id));
            if(changed==0) throw new ApiError(409, ErrorMessage.CHANGE_NOT_ALLOWED);
        } else if(!BookingStatus.CHANGE_PENDING.equals(current.status())) {
            throw new ApiError(409, ErrorMessage.CHANGE_NOT_ALLOWED);
        } else {
            var existing=bookingQueryService.map(current.changeRequest());
            if(!Objects.equals(existing.get("checkIn"),dates.checkIn().toString())||!Objects.equals(existing.get("checkOut"),dates.checkOut().toString()))
                throw new ApiError(409, ErrorMessage.CHANGE_IN_PROGRESS);
        }
        bookingRecoveryService.advance(id);
        var result=bookingQueryService.row(id);
        if(result.failure()!=null) return new BookingOutcome(Kind.REJECTED, bookingQueryService.failure(result.failure()));
        return new BookingOutcome(BookingStatus.CHANGE_PENDING.equals(result.status()) ? Kind.PENDING : Kind.COMPLETE, bookingQueryService.view(result));
    }
}
