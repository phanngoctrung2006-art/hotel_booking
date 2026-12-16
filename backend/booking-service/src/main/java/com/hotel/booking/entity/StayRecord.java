package com.hotel.booking.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;

@Entity
@Table(name = "stay_records")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@IdClass(StayRecordId.class)
public class StayRecord {
    @Id
    private long bookingId;
    @Id
    private long roomId;
    private Instant actualCheckIn;
    private Instant actualCheckOut;
}
