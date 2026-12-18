package com.hotel.room.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "stayviet.maintenance.enabled", havingValue = "true", matchIfMissing = true)
public class RoomWorker {
    private final RoomAllocationService roomAllocationService;

    public RoomWorker(RoomAllocationService roomAllocationService) {
        this.roomAllocationService = roomAllocationService;
    }

    @Scheduled(fixedDelay = 30000)
    public void expire() {
        roomAllocationService.expire();
    }
}
