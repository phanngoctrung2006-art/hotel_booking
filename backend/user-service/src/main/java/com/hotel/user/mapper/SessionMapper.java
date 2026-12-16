package com.hotel.user.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import com.hotel.user.dto.SessionResponse;
import com.hotel.common.Identity.Actor;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SessionMapper {
    @Mapping(target = "user", source = "user")
    @Mapping(target = "name", source = "name")
    SessionResponse toResponse(String token, Actor user, String name);

    SessionResponse.User toUser(Actor user);
}
