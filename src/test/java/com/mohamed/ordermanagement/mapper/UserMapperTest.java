package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.dto.response.CreationResponseDTO;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    private final UserMapper userMapper = Mappers.getMapper(UserMapper.class);

    @Test
    void shouldMapUserIdToCreationResponseId() {
        UUID userId = UUID.randomUUID();

        CreationResponseDTO response = userMapper.toCreationResponse(userId);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(userId);
    }
}
