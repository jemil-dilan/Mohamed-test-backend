package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.common.exception.EmailAlreadyExistsException;
import com.mohamed.ordermanagement.common.exception.PasswordMismatchException;
import com.mohamed.ordermanagement.domain.user.Role;
import com.mohamed.ordermanagement.domain.user.User;
import com.mohamed.ordermanagement.dto.request.SignupDTO;
import com.mohamed.ordermanagement.mapper.UserMapper;
import com.mohamed.ordermanagement.dto.request.SignupDTO;
import com.mohamed.ordermanagement.dto.response.UserProfileResponse;
import com.mohamed.ordermanagement.mapper.UserMapper;
import com.mohamed.ordermanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        UserMapper userMapper = Mappers.getMapper(UserMapper.class);
        userService = new UserService(userRepository, passwordEncoder, userMapper);
    }

    @Test
    void shouldRegisterUserWithNormalizedEmailHashedPasswordAndUserRole() {
        var user = new User(UUID.randomUUID(), "jemil@example.com", "$2a$10$hashed", Role.USER, LocalDateTime.now());
        when(userRepository.existsByEmail(user.getEmail())).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = userService.signup(
                new SignupDTO("  Jemil@Example.COM  ", "Password123!", "Password123!")
        );

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User savedUser = captor.getValue();

        assertThat(response).isEqualTo(savedUser.getId());
        assertThat(savedUser.getEmail()).isEqualTo("jemil@example.com");
        assertThat(savedUser.getPasswordHash()).isEqualTo("$2a$10$hashed");
        assertThat(savedUser.getRole()).isEqualTo(Role.USER);
        assertThat(savedUser.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldRejectDuplicateEmail() {
        SignupDTO signupDTO = new SignupDTO("jemil@example.com", "Password123!", "Password123!");
        when(userRepository.existsByEmail("jemil@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.signup(signupDTO))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectPasswordConfirmationMismatch() {
        SignupDTO signupDTO = new SignupDTO("jemil@example.com", "Password123!", "Different123!");

        assertThatThrownBy(() -> userService.signup(
                signupDTO
        ))
                .isInstanceOf(PasswordMismatchException.class);

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldReturnProfileForAuthenticatedEmail() {
        User user = User.create("jemil@example.com", "$2a$10$hashed");
        when(userRepository.findByEmail("jemil@example.com"))
                .thenReturn(Optional.of(user));

        User response = userService.getProfile("Jemil@Example.com");

        assertThat(response.getId()).isEqualTo(user.getId());
        assertThat(response.getEmail()).isEqualTo("jemil@example.com");
        assertThat(response.getRole()).isEqualTo(Role.USER);
        assertThat(response.getCreatedAt()).isEqualTo(user.getCreatedAt());
    }

    @Test
    void shouldRejectProfileForUnknownAuthenticatedEmail() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getProfile("missing@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
