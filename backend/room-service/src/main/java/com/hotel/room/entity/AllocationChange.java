package com.hotel.room.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Entity
@Table(name = "allocation_changes")
@IdClass(AllocationChange.Key.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class AllocationChange {
    public record Key(Long bookingId, String changeId) implements Serializable {}

    @Id
    private Long bookingId;
    @Id
    private String changeId;
    private String result;
}
