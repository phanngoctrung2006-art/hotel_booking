package com.hotel.notification.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.notification.mapper.NotificationMapper;
import com.hotel.notification.dto.*;
import com.hotel.common.enums.ErrorMessage;
import tools.jackson.databind.ObjectMapper;
import com.hotel.common.ApiError;
import com.hotel.notification.consumer.NotificationQueue;
import com.hotel.notification.dto.NotificationEvent;
import com.hotel.notification.entity.Notification;
import com.hotel.notification.mail.NotificationMailer;
import com.hotel.notification.repository.NotificationRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationService {
    private final NotificationRepository repository;
    private final NotificationQueue queue;
    private final NotificationMailer mailer;
    private final ObjectMapper json;

    private final NotificationMapper mapper;

    public NotificationService(NotificationMapper mapper, NotificationRepository repository, NotificationQueue queue,
                               NotificationMailer mailer, ObjectMapper json) {
        this.mapper = mapper;
        this.repository = repository;
        this.queue = queue;
        this.mailer = mailer;
        this.json = json;
    }

    public QueuedResponse enqueue(NotificationEvent event) {
        if (event.eventId() == null || event.email() == null || event.subject() == null || event.message() == null
            || event.type() == null
            || (!event.isOtp() && event.userId() == null)) throw ApiError.invalid(ErrorMessage.INVALID_NOTIFICATION_EVENT);
        if (event.isOtp() && !mailer.configured()) throw new ApiError(503, ErrorMessage.SMTP_UNAVAILABLE);
        try {
            queue.publish(json.writeValueAsString(event));
            log.info("SNS event published bookingId={} eventId={} type={}", event.bookingId(), event.eventId(), event.type());
            return new QueuedResponse(true);
        } catch (Exception e) {
            log.warn("SNS publish failed bookingId={} eventId={} error={}", event.bookingId(), event.eventId(), e.getClass().getSimpleName());
            throw new ApiError(503, ErrorMessage.QUEUE_UNAVAILABLE);
        }
    }

    public List<NotificationResponse> list(long userId) {
        try {
            return repository.findForUser(userId).stream().map(mapper::toResponse).toList();
        } catch (RuntimeException e) {
            throw unavailable();
        }
    }

    public ReadResponse markRead(long userId, String id) {
        if (!id.matches("[a-f0-9-]{36}")) throw ApiError.missing();
        try {
            return new ReadResponse(repository.markRead(userId, id).orElseThrow(ApiError::missing));
        } catch (ApiError e) {
            throw e;
        } catch (RuntimeException e) {
            throw unavailable();
        }
    }

    public boolean deliver(NotificationEvent event) {
        var claim = repository.claimDelivery(event);
        if (claim.owner() == null) {
            log.debug("Notification claim unavailable bookingId={} eventId={} alreadySent={}", event.bookingId(), event.eventId(), claim.alreadySent());
            return claim.alreadySent();
        }
        log.info("DynamoDB delivery claimed bookingId={} eventId={} type={}", event.bookingId(), event.eventId(), event.type());
        try {
            mailer.send(event);
        } catch (RuntimeException failure) {
            try {
                repository.releaseDelivery(event, claim.owner());
            } catch (RuntimeException releaseFailure) {
                failure.addSuppressed(releaseFailure);
            }
            throw failure;
        }
        // Do not release on an ambiguous completion write; the lease bounds recovery.
        repository.markSent(event, claim.owner());
        log.info("DynamoDB delivery marked sent bookingId={} eventId={} type={}", event.bookingId(), event.eventId(), event.type());
        return true;
    }

    private ApiError unavailable() {
        return new ApiError(503, ErrorMessage.NOTIFICATIONS_UNAVAILABLE);
    }
}
