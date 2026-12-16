package com.hotel.notification.controller;

import com.hotel.notification.dto.*;
import com.hotel.common.Identity.Actor;
import com.hotel.notification.dto.NotificationEvent;
import com.hotel.notification.entity.Notification;
import com.hotel.notification.service.NotificationService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping("/internal/events")
    public QueuedResponse enqueue(@RequestBody NotificationEvent event) {
        return service.enqueue(event);
    }

    @GetMapping("/api/notifications")
    public List<NotificationResponse> list(@AuthenticationPrincipal Actor actor) {
        return service.list(actor.id());
    }

    @PatchMapping("/api/notifications/{id}/read")
    public ReadResponse markRead(@AuthenticationPrincipal Actor actor, @PathVariable String id) {
        return service.markRead(actor.id(), id);
    }
}
