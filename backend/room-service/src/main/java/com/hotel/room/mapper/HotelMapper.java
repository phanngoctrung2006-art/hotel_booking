package com.hotel.room.mapper;

import com.hotel.room.dto.HotelRequest;
import com.hotel.room.entity.Hotel;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface HotelMapper {
    @Mapping(target = "amenities", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "timeZone", ignore = true)
    @Mapping(target = "address", defaultValue = "")
    @Mapping(target = "description", defaultValue = "")
    @Mapping(target = "imageUrl", defaultValue = "")
    Hotel toEntity(HotelRequest request);

    @InheritConfiguration(name = "toEntity")
    void update(HotelRequest request, @MappingTarget Hotel hotel);
}
