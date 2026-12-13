package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.domain.user.User;
import com.mohamed.ordermanagement.dto.request.LoginDTO;
import com.mohamed.ordermanagement.dto.response.LoginResponseDTO;
import com.mohamed.ordermanagement.repository.UserRepository;
import com.mohamed.ordermanagement.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(authenticationManager, userRepository, jwtService);
    }

    @Test
    void shouldReturnTokenForValidCredentials() {
        User user = User.create("jemil@example.com", "hashed-password");

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "jemil@example.com",
                null,
                List.of()
        );

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authentication);
        when(userRepository.findByEmail("jemil@example.com"))
                .thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        LoginResponseDTO response = authService.login(
                new LoginDTO("  Jemil@Example.COM  ", "Password123!")
        );

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
    }

    @Test
    void shouldRejectInvalidCredentials() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(
                new LoginDTO("jemil@example.com", "WrongPassword123!")
        )).isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(userRepository, jwtService);
    }
}
