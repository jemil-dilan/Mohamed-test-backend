package com.mohamed.ordermanagement.dto.response;

import com.mohamed.ordermanagement.domain.user.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String email,
        Role role,
        LocalDateTime createdAt
) {
}
