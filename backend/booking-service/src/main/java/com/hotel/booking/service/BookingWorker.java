package com.hotel.booking.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "stayviet.maintenance.enabled", havingValue = "true", matchIfMissing = true)
public class BookingWorker {
    private final BookingRecoveryService bookingRecoveryService;
    private final GuestDocumentService guestDocumentService;
    private final StayService stayService;

    public BookingWorker(BookingRecoveryService bookingRecoveryService, GuestDocumentService guestDocumentService, StayService stayService) {
        this.bookingRecoveryService = bookingRecoveryService;
        this.guestDocumentService = guestDocumentService;
        this.stayService = stayService;
    }

    @Scheduled(fixedDelay = 3000)
    public void reconcile() {
        bookingRecoveryService.reconcile();
    }

    @Scheduled(fixedDelay = 30000)
    public void reconcileCompletedStays() {
        stayService.reconcileCompletedStays();
    }

    @Scheduled(fixedDelay = 3600000)
    public void removeExpiredDocuments() {
        guestDocumentService.removeExpiredDocuments();
    }
}
