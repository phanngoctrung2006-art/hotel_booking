package com.hotel.room.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Entity
@Table(name = "room_inventory")
@IdClass(RoomNight.Key.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class RoomNight {
    public record Key(Long roomId, LocalDate stayDate) implements Serializable {}

    @Id
    private Long roomId;
    @Id
    private LocalDate stayDate;
    private Long bookingId;
}
