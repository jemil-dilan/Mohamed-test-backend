package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.domain.user.User;
import com.mohamed.ordermanagement.dto.response.CreationResponseDTO;
import com.mohamed.ordermanagement.dto.response.UserProfileDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {

    @Mapping(target = "id", source = "userId")
    CreationResponseDTO toCreationResponse(UUID userId);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "role", source = "role")
    @Mapping(target = "createdAt", source = "createdAt")
    UserProfileDTO toProfileResponse(User user);
}
