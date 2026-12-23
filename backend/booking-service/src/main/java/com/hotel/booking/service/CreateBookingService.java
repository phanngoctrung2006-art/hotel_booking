package com.hotel.booking.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.booking.entity.BookingRecord;
import com.hotel.common.enums.UserRole;
import com.hotel.common.enums.ErrorMessage;
import com.hotel.common.enums.ErrorCode;

import com.hotel.booking.enums.BookingStatus;

import com.hotel.common.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import com.hotel.booking.dto.BookingOutcome;
import com.hotel.booking.dto.BookingOutcome.Kind;
import org.springframework.transaction.support.TransactionTemplate;
import com.hotel.booking.dto.*;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.GuestDocumentRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import java.time.temporal.ChronoUnit;

@Service
@Slf4j
public class CreateBookingService {
    private final BookingRecoveryService bookingRecoveryService;
    private final BookingQueryService bookingQueryService;
    private final BookingRepository repository;
    private final GuestDocumentRepository guestDocumentRepository;
    private final TransactionTemplate tx;

    public CreateBookingService(BookingRecoveryService bookingRecoveryService, BookingQueryService bookingQueryService, BookingRepository repository, GuestDocumentRepository guestDocumentRepository, TransactionTemplate tx) {
        this.bookingRecoveryService = bookingRecoveryService;
        this.bookingQueryService = bookingQueryService;
        this.repository = repository;
        this.guestDocumentRepository = guestDocumentRepository;
        this.tx = tx;
    }

    public BookingOutcome create(Actor actor, String key, CreateBookingRequest request) {

        actor.require(UserRole.CUSTOMER);
        if (key.isBlank() || key.length() > 100) throw ApiError.invalid(ErrorMessage.INVALID_BOOKING_SELECTION);
        String data=bookingRecoveryService.write(request);
        String hash=hash(data);
        var previous = repository.findByUserIdAndIdempotencyKey(actor.id(), key);
        if (previous.isPresent()) return replay(previous.get(), hash);

        // Date eligibility applies only to a new order, not a replay of an already-accepted key.
        validateNewBooking(request);
        long id;
        try {
            id=Objects.requireNonNull(tx.execute(ignored -> {
                var pending = BookingRecord.pending(actor.id(), actor.email(), actor.name(), request.hotelId(), key,
                    hash, data, request.checkIn(), request.checkOut(), repository.nextDeadline().toInstant());
                long inserted = repository.saveAndFlush(pending).id();
                bookingRecoveryService.recordHistory(inserted,null,BookingStatus.PENDING);
                Set<String> documents = new HashSet<>();
                for (var slot:request.slots()) for (var guest:slot.guests()) {
                    if (!documents.add(guest.documentId()) || guestDocumentRepository.attachDocument(inserted, guest.documentId(), actor.id())!=1)
                        throw ApiError.invalid(ErrorMessage.INVALID_GUEST_DOCUMENT);
                }
                return inserted;
            }));
        } catch (DataIntegrityViolationException e) {
            var existing = repository.findByUserIdAndIdempotencyKey(actor.id(), key).orElseThrow(() -> e);
            return replay(existing, hash);
        }
        log.info("Booking created bookingId={} userId={} hotelId={} roomCount={}", id, actor.id(), request.hotelId(), request.slots().size());
        return result(id);
    }

    private BookingOutcome replay(BookingRecord existing, String hash) {
        if (!hash.equals(existing.requestHash())) throw new ApiError(409, ErrorMessage.IDEMPOTENCY_KEY_REUSED);
        log.info("Booking request replayed bookingId={}", existing.id());
        return result(existing.id());
    }

    private BookingOutcome result(long id) {
        bookingRecoveryService.advance(id);
        var current=bookingQueryService.row(id);
        var status=current.status();
        if (BookingStatus.FAILED.equals(status) && current.failure()!=null) {
            var failure=bookingQueryService.failure(current.failure());
            var kind = ErrorCode.NOT_FOUND.name().equals(failure.code()) ? Kind.NOT_FOUND : Kind.REJECTED;
            return new BookingOutcome(kind, failure);
        }
        Kind outcome = switch (status) {
            case CONFIRMED -> Kind.CONFIRMED;
            case CHECKED_IN, COMPLETED, CANCELLED -> Kind.COMPLETE;
            case EXPIRED -> Kind.EXPIRED;
            case FAILED -> Kind.REJECTED;
            case PENDING, AWAITING_APPROVAL, APPROVAL_PENDING, RELEASE_PENDING, CHANGE_PENDING, CANCEL_PENDING -> Kind.PENDING;
        };
        return new BookingOutcome(outcome, bookingQueryService.view(current));
    }

    private void validateNewBooking(CreateBookingRequest input) {
        if (input.hotelId()<1||input.checkIn()==null||input.checkOut()==null
            ||!input.checkOut().isAfter(input.checkIn())||ChronoUnit.DAYS.between(input.checkIn(),input.checkOut())>30
            ||input.checkIn().isBefore(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")))
            ||input.slots()==null||input.slots().isEmpty()||input.slots().size()>20) throw ApiError.invalid(ErrorMessage.INVALID_BOOKING_SELECTION);
        for (var slot:input.slots()) {
            if (slot==null||slot.slotId()==null||slot.slotId().isBlank()||slot.slotId().length()>64||slot.roomTypeId()<1||slot.guests()==null||slot.guests().isEmpty()||slot.guests().size()>12)
                throw ApiError.invalid(ErrorMessage.GUEST_DETAILS_REQUIRED);
            for (var guest:slot.guests()) if (guest==null||guest.documentId()==null||guest.name()==null||guest.name().isBlank()||guest.name().length()>120)
                throw ApiError.invalid(ErrorMessage.GUEST_NAME_AND_DOCUMENT_REQUIRED);
        }
    }

    String hash(String value) {
        try {return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}
        catch(Exception e){throw new IllegalStateException(e);}
    }
}
