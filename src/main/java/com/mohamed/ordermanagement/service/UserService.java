package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.common.exception.EmailAlreadyExistsException;
import com.mohamed.ordermanagement.common.exception.PasswordMismatchException;
import com.mohamed.ordermanagement.dto.request.SignupDTO;
import com.mohamed.ordermanagement.dto.response.CreationResponse;
import com.mohamed.ordermanagement.entity.User;
import com.mohamed.ordermanagement.mapper.UserMapper;
import com.mohamed.ordermanagement.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UUID signup(SignupDTO request) {
        String normalizedEmail = normalizeEmail(request.email());

        if (!request.password().equals(request.confirmPassword())) {
            throw new PasswordMismatchException();
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException();
        }

        User user = User.create(
                normalizedEmail,
                passwordEncoder.encode(request.password())
        );
         userRepository.save(user);
         return user.getId();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
