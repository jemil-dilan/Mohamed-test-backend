package com.mohamed.ordermanagement.dto.request;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SignupDTOTest {

    @Test
    void shouldTrimEmailOnConstruction() {
        SignupDTO dto = new SignupDTO("  Jemil@Example.COM  ", "Password123!", "Password123!");

        assertThat(dto.email()).isEqualTo("Jemil@Example.COM");
    }

    @Test
    void shouldKeepNullEmailAsNull() {
        SignupDTO dto = new SignupDTO(null, "Password123!", "Password123!");

        assertThat(dto.email()).isNull();
    }

    @Test
    void shouldKeepPasswordAndConfirmationUnchanged() {
        SignupDTO dto = new SignupDTO("jemil@example.com", " Password123! ", " Password123! ");

        assertThat(dto.password()).isEqualTo(" Password123! ");
        assertThat(dto.confirmPassword()).isEqualTo(" Password123! ");
    }
}
