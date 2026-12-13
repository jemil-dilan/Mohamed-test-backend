package com.mohamed.ordermanagement.controller;

import com.mohamed.ordermanagement.dto.request.SignupDTO;
import com.mohamed.ordermanagement.dto.response.CreationResponse;
import com.mohamed.ordermanagement.mapper.UserMapper;
import com.mohamed.ordermanagement.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @PostMapping("/signup")
    public ResponseEntity<CreationResponse> signup(
            @Valid @RequestBody SignupDTO request
    ) {
        var response = userService.signup(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userMapper.toCreationResponse(response));
    }
}
