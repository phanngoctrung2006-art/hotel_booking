package com.hotel.common.client;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationClient {
    private final RestClient client;

    public NotificationClient(
            @Value("${NOTIFICATION_URL:http://127.0.0.1:${NOTIFICATION_SERVICE_PORT:8084}}") String url,
            @Value("${HOTEL_INTERNAL_SECRET}") String secret) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        client = RestClient.builder().baseUrl(url).defaultHeader("X-Internal-Key", secret).requestFactory(factory).build();
    }

    public void publish(Object event) {
        client.post().uri("/internal/events").contentType(MediaType.APPLICATION_JSON)
            .body(event).retrieve().toBodilessEntity();
    }
}
