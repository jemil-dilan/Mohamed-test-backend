package com.mohamed.ordermanagement.controller;

import com.mohamed.ordermanagement.config.OpenApiConfig;
import com.mohamed.ordermanagement.domain.user.User;
import com.mohamed.ordermanagement.dto.request.LoginDTO;
import com.mohamed.ordermanagement.dto.request.SignupDTO;
import com.mohamed.ordermanagement.dto.response.CreationResponseDTO;
import com.mohamed.ordermanagement.dto.response.LoginResponseDTO;
import com.mohamed.ordermanagement.dto.response.UserProfileDTO;
import com.mohamed.ordermanagement.mapper.UserMapper;
import com.mohamed.ordermanagement.service.AuthService;
import com.mohamed.ordermanagement.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Users", description = "Registration, authentication and profile")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;
    private final AuthService authService;

    @PostMapping("/signup")
    @Operation(
            summary = "Register a new user",
            description = "Creates a USER account. Roles cannot be chosen by the client."
    )
    public ResponseEntity<CreationResponseDTO> signup(
            @Valid @RequestBody SignupDTO request
    ) {
        var response = userService.signup(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userMapper.toCreationResponse(response));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive a JWT")
    public ResponseEntity<LoginResponseDTO> login(
            @Valid @RequestBody LoginDTO request
    ) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's profile")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
    public ResponseEntity<UserProfileDTO> me(Authentication authentication) {
        User profile = userService.getProfile(authentication.getName());
        return ResponseEntity.ok(userMapper.toProfileResponse(profile));
    }
}
