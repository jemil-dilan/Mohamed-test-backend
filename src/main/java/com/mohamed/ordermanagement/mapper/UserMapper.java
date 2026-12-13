package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.dto.response.CreationResponse;
import com.mohamed.ordermanagement.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {

    @Mapping(target = "id", source = "userId")
    CreationResponse toCreationResponse(UUID userId);
}
