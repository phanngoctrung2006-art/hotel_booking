package com.hotel.booking.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import com.hotel.common.dto.AllocationResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RoomClient {
    private static final String ALLOCATIONS = "/internal/room-allocations/{id}";
    private final RestClient client;

    public RoomClient(@Value("${ROOM_URL:http://127.0.0.1:${ROOM_SERVICE_PORT:8082}}") String url,
                      @Value("${HOTEL_INTERNAL_SECRET}") String secret) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(6));
        client = RestClient.builder().baseUrl(url).defaultHeader("X-Internal-Key", secret).requestFactory(factory).build();
    }

    public AllocationResponse status(long id) {
        return client.get().uri(ALLOCATIONS, id).retrieve().body(AllocationResponse.class);
    }

    public AllocationResponse hold(long id, Map<String, Object> request) {
        return client.put().uri(ALLOCATIONS + "/hold", id).body(request).retrieve().body(AllocationResponse.class);
    }

    public AllocationResponse confirm(long id) {
        return client.put().uri(ALLOCATIONS + "/confirm", id).retrieve().body(AllocationResponse.class);
    }

    public AllocationResponse change(long id, Map<String, Object> request) {
        return client.put().uri(ALLOCATIONS + "/change", id).body(request).retrieve().body(AllocationResponse.class);
    }

    public void release(long id) {
        client.put().uri(ALLOCATIONS + "/release", id).retrieve().toBodilessEntity();
    }
}
