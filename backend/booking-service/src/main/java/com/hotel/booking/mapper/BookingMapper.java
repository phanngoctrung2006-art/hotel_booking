package com.hotel.booking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import com.hotel.booking.dto.HistoryResponse;
import com.hotel.booking.dto.StayResponse;
import com.hotel.booking.enums.BookingStatus;
import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BookingMapper {
    @Mapping(target = "status", expression = "java(status == null ? null : status.label())")
    HistoryResponse history(BookingStatus status, Instant occurredAt);
    StayResponse stay(long room_id, Instant actual_check_in, Instant actual_check_out);
}
