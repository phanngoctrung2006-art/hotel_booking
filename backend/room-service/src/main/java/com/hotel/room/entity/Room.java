package com.hotel.room.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Entity
@Table(name = "rooms")
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long roomTypeId;
    private String number;
    private boolean active;

    public Room(long roomTypeId, String number, boolean active) {
        this.roomTypeId = roomTypeId;
        this.number = number;
        this.active = active;
    }

    public void changeAvailability(boolean active) {
        this.active = active;
    }
}
