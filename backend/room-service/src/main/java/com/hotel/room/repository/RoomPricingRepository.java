package com.hotel.room.repository;

import com.hotel.room.entity.RoomPrice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomPricingRepository extends JpaRepository<RoomPrice, RoomPrice.Key> {}
