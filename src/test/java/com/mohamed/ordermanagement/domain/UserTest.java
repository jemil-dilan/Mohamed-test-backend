package com.mohamed.ordermanagement.domain;

import com.mohamed.ordermanagement.domain.user.Role;
import com.mohamed.ordermanagement.domain.user.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void shouldCreateUserWithGeneratedIdHashedPasswordUserRoleAndTimestamp() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        User user = User.create("jemil@example.com", "$2a$10$hashed");

        LocalDateTime after = LocalDateTime.now().plusSeconds(1);

        assertThat(user.getId()).isNotNull();
        assertThat(user.getEmail()).isEqualTo("jemil@example.com");
        assertThat(user.getPasswordHash()).isEqualTo("$2a$10$hashed");
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.getCreatedAt()).isBetween(before, after);
    }

    @Test
    void shouldGenerateDifferentIdsForEachCreatedUser() {
        User first = User.create("first@example.com", "hash");
        User second = User.create("second@example.com", "hash");

        assertThat(first.getId()).isNotEqualTo(second.getId());
    }

    @Test
    void shouldBeEqualWhenIdsMatch() {
        UUID id = UUID.randomUUID();
        User user = new User(id, "a@example.com", "hash", Role.USER, LocalDateTime.now());
        User sameId = new User(id, "b@example.com", "other", Role.ADMIN, LocalDateTime.now());

        assertThat(user).isEqualTo(sameId);
        assertThat(user).hasSameHashCodeAs(sameId);
    }

    @Test
    void shouldNotBeEqualWhenIdsDiffer() {
        User user = new User(UUID.randomUUID(), "a@example.com", "hash", Role.USER, LocalDateTime.now());
        User other = new User(UUID.randomUUID(), "a@example.com", "hash", Role.USER, LocalDateTime.now());

        assertThat(user).isNotEqualTo(other);
    }

    @Test
    void shouldNotBeEqualToNullOrDifferentType() {
        User user = User.create("jemil@example.com", "hash");

        assertThat(user).isNotEqualTo(null);
        assertThat(user).isNotEqualTo("not a user");
    }

    @Test
    void shouldBeEqualToItself() {
        User user = User.create("jemil@example.com", "hash");

        assertThat(user).isEqualTo(user);
    }
}
