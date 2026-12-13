package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.dto.request.LoginDTO;
import com.mohamed.ordermanagement.dto.response.LoginResponseDTO;
import com.mohamed.ordermanagement.domain.user.User;
import com.mohamed.ordermanagement.repository.UserRepository;
import com.mohamed.ordermanagement.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public LoginResponseDTO login(LoginDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().trim().toLowerCase(Locale.ROOT),
                        request.password()
                )
        );

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));

        String accessToken = jwtService.generateToken(user);

        return new LoginResponseDTO(
                accessToken,
                "Bearer",
                jwtService.getExpirationSeconds()
        );
    }
}
