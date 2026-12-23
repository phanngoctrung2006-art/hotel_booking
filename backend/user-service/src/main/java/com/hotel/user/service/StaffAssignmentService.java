package com.hotel.user.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.enums.UserRole;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.*;
import java.util.*;
import com.hotel.user.dto.*;
import com.hotel.user.repository.AccountRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class StaffAssignmentService {
    private final AccountSessions accountSessions;
    private final AccountRepository repository;

    public StaffAssignmentService(AccountSessions accountSessions, AccountRepository repository) {
        this.accountSessions = accountSessions;
        this.repository = repository;
    }

    public void assign(Actor actor, AssignStaffRequest assignment) {

        currentActor(actor.id()).require(UserRole.ADMIN);
        if (assignment.hotelId() < 1) throw ApiError.invalid(ErrorMessage.INVALID_HOTEL);
        if (repository.assignStaff(assignment.hotelId(), accountSessions.email(assignment.email())) == 0) throw ApiError.missing();
        log.info("Staff assignment updated actorId={} hotelId={}", actor.id(), assignment.hotelId());
    }

    public List<StaffResponse> list(Actor actor) {
        currentActor(actor.id()).require(UserRole.ADMIN);
        return repository.findByRoleOrderByNameAscIdAsc(UserRole.STAFF).stream()
            .map(user -> new StaffResponse(user.id(), user.name(), user.email(), user.hotelId()))
            .toList();
    }

    public void revoke(Actor actor, long id) {
        currentActor(actor.id()).require(UserRole.ADMIN);
        if (repository.revokeStaff(id) == 0) throw ApiError.missing();
        log.info("Staff role revoked actorId={} staffId={}", actor.id(), id);
    }

    public Identity.Actor currentActor(long id) {
        var matches=repository.findByIdAndVerifiedTrue(id);
        if(matches.isEmpty()) throw ApiError.missing();
        return accountSessions.actor(matches.get(0));
    }
}
