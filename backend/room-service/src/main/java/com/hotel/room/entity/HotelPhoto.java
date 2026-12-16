package com.hotel.room.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "hotel_photos")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class HotelPhoto {
    @Id
    private String id;
    private Long hotelId;
    private Long roomId;
    private String mime;
    private byte[] content;
    @Column(insertable = false, updatable = false)
    private Instant uploadedAt;
}
