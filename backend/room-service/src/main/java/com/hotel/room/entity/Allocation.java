package com.hotel.room.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import com.hotel.common.enums.AllocationState;

@Entity
@Table(name = "allocations")
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Allocation {
    @Id
    private Long bookingId;
    private Long hotelId;
    @Enumerated(EnumType.STRING)
    private AllocationState state;
    private String result;
    private String payloadHash;
    private Instant expiresAt;
}
