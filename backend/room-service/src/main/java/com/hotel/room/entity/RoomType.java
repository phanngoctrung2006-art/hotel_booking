package com.hotel.room.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "room_types")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoomType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long hotelId;
    private String name;
    private int capacity;
    private BigDecimal basePrice;

    public RoomType(long hotelId, String name, int capacity, BigDecimal basePrice) {
        this.hotelId = hotelId;
        this.name = name;
        this.capacity = capacity;
        this.basePrice = basePrice;
    }
}
