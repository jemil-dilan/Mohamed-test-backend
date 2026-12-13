package com.mohamed.ordermanagement.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserProfileDTO(
        UUID id,
        String email,
        String role,
        LocalDateTime createdAt
) {
}
