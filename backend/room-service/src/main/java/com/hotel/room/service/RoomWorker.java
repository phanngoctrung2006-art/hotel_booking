package com.hotel.room.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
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
