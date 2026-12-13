package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.dto.response.CreationResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {

    @Mapping(target = "id", source = "userId")
    CreationResponseDTO toCreationResponse(UUID userId);
}
