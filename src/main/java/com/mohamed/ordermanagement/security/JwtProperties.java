package com.mohamed.ordermanagement.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(

        @NotBlank(message = "JWT secret must be configured")
        @Size(min = 32, message = "JWT secret must contain at least 32 characters")
        String secret,

        @NotNull(message = "JWT expiration must be configured")
        Duration expiration
) {
}
