package com.hotel.room.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Entity
@Table(name = "room_prices")
@IdClass(RoomPrice.Key.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class RoomPrice {
    public record Key(Long roomId, LocalDate priceDate) implements Serializable {}

    @Id
    private Long roomId;
    @Id
    private LocalDate priceDate;
    private BigDecimal price;
}
