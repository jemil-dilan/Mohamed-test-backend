package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.domain.Product;
import com.mohamed.ordermanagement.dto.response.ProductResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProductMapper {

    ProductResponse toResponse(Product product);
}
