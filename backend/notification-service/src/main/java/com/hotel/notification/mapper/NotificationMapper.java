package com.hotel.notification.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import com.hotel.notification.dto.NotificationResponse;
import com.hotel.notification.entity.Notification;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NotificationMapper {
    NotificationResponse toResponse(Notification notification);
}
