package com.mohamed.ordermanagement.controller;

import com.mohamed.ordermanagement.dto.request.LoginDTO;
import com.mohamed.ordermanagement.dto.request.SignupDTO;
import com.mohamed.ordermanagement.dto.response.CreationResponseDTO;
import com.mohamed.ordermanagement.dto.response.LoginResponseDTO;
import com.mohamed.ordermanagement.mapper.UserMapper;
import com.mohamed.ordermanagement.service.AuthService;
import com.mohamed.ordermanagement.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;
    private final AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<CreationResponseDTO> signup(
            @Valid @RequestBody SignupDTO request
    ) {
        var response = userService.signup(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userMapper.toCreationResponse(response));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(
            @Valid @RequestBody LoginDTO request
    ) {
        return ResponseEntity.ok(authService.login(request));
    }
}
