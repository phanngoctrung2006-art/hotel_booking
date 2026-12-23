package com.hotel.notification.mail;

import lombok.extern.slf4j.Slf4j;
import com.hotel.notification.dto.NotificationEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class NotificationMailer {
    private final JavaMailSender sender;
    private final String from;

    public NotificationMailer(JavaMailSender sender, @Value("${SMTP_FROM:}") String from) {
        this.sender = sender;
        this.from = from;
    }

    public boolean configured() { return !from.isBlank(); }

    public void send(NotificationEvent event) {
        if (!configured()) throw new IllegalStateException("Configure SMTP_FROM to deliver mail");
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(event.email());
        message.setSubject(event.subject());
        message.setText(event.message());
        sender.send(message);
        log.info("SMTP delivery successful bookingId={} eventId={} type={}", event.bookingId(), event.eventId(), event.type());
    }
}
