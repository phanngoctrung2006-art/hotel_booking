package com.hotel.booking.service;


import lombok.extern.slf4j.Slf4j;
import com.hotel.common.enums.NotificationText;
import com.hotel.common.enums.ErrorCode;
import com.hotel.booking.enums.BookingStatus;

import tools.jackson.databind.ObjectMapper;
import com.hotel.common.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import com.hotel.booking.client.RoomClient;
import com.hotel.booking.dto.BookingOutcome;
import com.hotel.booking.entity.BookingRecord;
import org.springframework.transaction.support.TransactionTemplate;
import com.hotel.booking.dto.*;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.GuestDocumentRepository;
import com.hotel.booking.repository.BookingOutboxRepository;
import com.hotel.booking.repository.BookingHistoryRepository;
import com.hotel.booking.entity.BookingHistory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import java.util.function.IntSupplier;
import tools.jackson.core.JacksonException;
import com.hotel.common.dto.AllocationResponse;
import com.hotel.common.enums.AllocationState;
import com.hotel.common.enums.NotificationEventType;

@Service
@Slf4j
public class BookingRecoveryService {
    private final BookingQueryService bookingQueryService;
    private final BookingRepository repository;
    private final GuestDocumentRepository guestDocumentRepository;
    private final BookingOutboxRepository bookingOutboxRepository;
    private final BookingHistoryRepository bookingHistoryRepository;
    private final TransactionTemplate tx;
    private final ObjectMapper json;
    private final RoomClient room;

    public BookingRecoveryService(BookingQueryService bookingQueryService, BookingRepository repository, GuestDocumentRepository guestDocumentRepository, BookingOutboxRepository bookingOutboxRepository, BookingHistoryRepository bookingHistoryRepository, TransactionTemplate tx, ObjectMapper json, RoomClient room) {
        this.bookingQueryService = bookingQueryService;
        this.repository = repository;
        this.guestDocumentRepository = guestDocumentRepository;
        this.bookingOutboxRepository = bookingOutboxRepository;
        this.bookingHistoryRepository = bookingHistoryRepository;
        this.tx = tx;
        this.json = json;
        this.room = room;
    }

    public void reconcile() {
        for (long id : repository.findPendingIds(PageRequest.of(0, 100))) advance(id);
    }

    void advance(long id) {
        var current=bookingQueryService.row(id);
        BookingStatus state = current.status();
        try {
            if (BookingStatus.CHANGE_PENDING.equals(state)) {
                var change=bookingQueryService.map(current.changeRequest());
                var updated=room.change(id, change);
                var checkIn=LocalDate.parse(change.get("checkIn").toString()).atTime(14,0)
                    .atZone(ZoneId.of(updated.timeZone())).toInstant();
                transition(id,BookingStatus.CHANGE_PENDING,BookingStatus.CONFIRMED,()->repository.commitChange(write(updated), change.get("checkIn"), change.get("checkOut"), Timestamp.from(checkIn), Timestamp.from(checkIn.minus(Duration.ofHours(24))), id, change.get("changeId")));
                return;
            }
            if (state == BookingStatus.CANCEL_PENDING) {
                room.release(id);
                complete(id, current, BookingStatus.CANCEL_PENDING, BookingStatus.CANCELLED, NotificationEventType.BOOKING_CANCELLED, null);
                return;
            }
            if (state == BookingStatus.RELEASE_PENDING) {
                releaseUnconfirmed(id, current.failure());
                return;
            }
            if (state == BookingStatus.APPROVAL_PENDING) {
                var allocation = room.confirm(id);
                if (allocation.state() == AllocationState.BOOKED) {
                    complete(id, current, state, BookingStatus.CONFIRMED, NotificationEventType.BOOKING_CONFIRMED, allocation);
                } else if (allocation.state() == AllocationState.EXPIRED || allocation.state() == AllocationState.RELEASED) {
                    expireHold(id, state);
                }
                return;
            }
            if (state == BookingStatus.AWAITING_APPROVAL) {
                if (!current.deadline().isAfter(Instant.now())) expireHold(id, state);
                return;
            }
            if (state != BookingStatus.PENDING) return;
            if (!current.deadline().isAfter(Instant.now())) {
                expireHold(id, state);
                return;
            }
            CreateBookingRequest request=json.readValue(current.request(),CreateBookingRequest.class);
            AllocationResponse allocation;
            try {
                allocation=room.status(id);
            } catch (HttpClientErrorException.NotFound e) {
                var slots=request.slots().stream().map(s -> Map.of("slotId",s.slotId(),"roomTypeId",s.roomTypeId(),"guests",s.guests().size())).toList();
                try {
                    allocation=room.hold(id, Map.of("hotelId",request.hotelId(),"checkIn",request.checkIn().toString(),"checkOut",request.checkOut().toString(),
                            "slots",slots,"deadline",current.deadline().toString()));
                } catch (HttpClientErrorException.NotFound missingHotel) {
                    String failure = missingHotel.getResponseBodyAsString();
                    if (!isDomainNotFound(failure)) throw missingHotel;
                    // Hold rejects an absent hotel; persist the rejection before asking Room for a release tombstone.
                    if (transition(id, BookingStatus.PENDING, BookingStatus.RELEASE_PENDING,
                            () -> repository.requestReleaseAfterFailure(id, failure)) == 1) {
                        releaseUnconfirmed(id, failure);
                    }
                    return;
                }
            }
            if (allocation.state() == AllocationState.HELD) {
                var held = allocation;
                transition(id, state, BookingStatus.AWAITING_APPROVAL,
                    () -> repository.awaitApproval(write(held), id));
                return;
            }
            if (allocation.state() == AllocationState.BOOKED) complete(id,current,BookingStatus.PENDING,BookingStatus.CONFIRMED,NotificationEventType.BOOKING_CONFIRMED,allocation);
            else if (allocation.state() == AllocationState.EXPIRED || allocation.state() == AllocationState.RELEASED)
                transition(id,BookingStatus.PENDING,BookingStatus.EXPIRED,()->repository.expirePending(id));
        } catch (HttpClientErrorException e) {
            log.warn("Booking processing rejected bookingId={} state={} httpStatus={}", id, state, e.getStatusCode().value());
            if (Set.of(400,409).contains(e.getStatusCode().value())) {
                if (BookingStatus.CHANGE_PENDING.equals(state)) {
                    transition(id,BookingStatus.CHANGE_PENDING,BookingStatus.CONFIRMED,()->repository.rejectChange(e.getResponseBodyAsString(), id, bookingQueryService.map(current.changeRequest()).get("changeId")));
                } else if (BookingStatus.PENDING.equals(state)) {
                    failBooking(id, BookingStatus.PENDING, e.getResponseBodyAsString());
                }
            }
        } catch (RestClientException e) {
            // The worker retries using the durable booking ID and state.
            log.warn("Booking processing deferred bookingId={} state={} error={}", id, state, e.getClass().getSimpleName());
        } catch (JacksonException e) { throw new IllegalStateException(e); }
    }

    private void expireHold(long id, BookingStatus state) {
        if (transition(id, state, BookingStatus.RELEASE_PENDING, () -> repository.requestRelease(id, state)) == 1)
            releaseUnconfirmed(id, null);
    }

    private boolean isDomainNotFound(String body) {
        try {
            var error = json.readTree(body);
            return error != null && ErrorCode.NOT_FOUND.name().equals(error.path("code").asText());
        } catch (JacksonException ignored) {
            return false;
        }
    }

    private void releaseUnconfirmed(long id, String failure) {
        room.release(id);
        if (failure == null) {
            transition(id, BookingStatus.RELEASE_PENDING, BookingStatus.EXPIRED, () -> repository.expireReleased(id));
        } else {
            failBooking(id, BookingStatus.RELEASE_PENDING, failure);
        }
    }

    private void failBooking(long id, BookingStatus previous, String failure) {
        boolean changed = Boolean.TRUE.equals(tx.execute(unused -> {
            if (repository.failBooking(failure, id, previous) == 1) {
                recordHistory(id, previous, BookingStatus.FAILED);
                guestDocumentRepository.detachDocuments(id);
                return true;
            }
            return false;
        }));
        if (changed) log.warn("Booking failed bookingId={} previousStatus={}", id, previous);
    }

    void complete(long id,BookingRecord current,BookingStatus previous,BookingStatus status,NotificationEventType event,AllocationResponse allocation) {
        String committedEvent = tx.execute(unused -> {
            int changed;
            if (allocation != null) {
                var checkIn=current.checkIn().atTime(14,0)
                    .atZone(ZoneId.of(allocation.timeZone())).toInstant();
                if (!checkIn.isAfter(Instant.now())) {
                    if(repository.requestRelease(id, previous)==1)
                        recordHistory(id,previous,BookingStatus.RELEASE_PENDING);
                    return null;
                }
                changed=repository.confirmBooking(status, write(allocation), checkIn, checkIn.minus(Duration.ofHours(24)), id, previous);
            } else {
                changed=repository.finishCancellation(status, id, previous);
            }
            if (changed==0) return null;
            recordHistory(id,previous,status);
            String eventId=UUID.randomUUID().toString();
            boolean confirmed=BookingStatus.CONFIRMED.equals(status);
            String subject=confirmed?NotificationText.BOOKING_CONFIRMED.getText():NotificationText.BOOKING_CANCELLED.getText();
            bookingOutboxRepository.insertEvent(eventId, id, event, write(
                Map.of("eventId",eventId,"bookingId",id,"type",event.name(),"schemaVersion",1,"occurredAt",Instant.now().toString(),
                    "userId",current.userId(),"email",current.email(),"subject",subject,"message",subject+" #"+id)));
            return eventId;
        });
        if (committedEvent != null) log.info("Booking finalized and outbox saved bookingId={} status={} eventId={} type={}", id, status, committedEvent, event);
    }

    int transition(long id,BookingStatus previous,BookingStatus next,IntSupplier update) {
        int result = Objects.requireNonNull(tx.execute(unused->{
            int changed=update.getAsInt();
            if(changed==1) recordHistory(id,previous,next);
            return changed;
        }));
        if (result == 1) log.info("Booking state changed bookingId={} previousStatus={} status={}", id, previous, next);
        return result;
    }

    void recordHistory(long id,BookingStatus previous,BookingStatus next) {
        bookingHistoryRepository.save(new BookingHistory(id, previous, next));
    }

    String write(Object data) {
        try {return json.writeValueAsString(data);} catch(Exception e){throw new IllegalStateException(e);}
    }
}
