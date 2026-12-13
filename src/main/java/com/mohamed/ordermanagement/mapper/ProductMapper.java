package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.common.response.PageResponse;
import com.mohamed.ordermanagement.domain.pagination.Pagination;
import com.mohamed.ordermanagement.domain.product.Product;
import com.mohamed.ordermanagement.dto.response.CreationResponseDTO;
import com.mohamed.ordermanagement.dto.response.ProductDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProductMapper {

    @Mapping(target = "id", source = "id")
    CreationResponseDTO toCreationResponse(UUID id);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "stock", source = "stock")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedAt", source = "updatedAt")
    ProductDTO toResponse(Product product);

    @Mapping(target = "content", source = "content")
    @Mapping(target = "page", source = "page")
    @Mapping(target = "size", source = "size")
    @Mapping(target = "totalElements", source = "totalElements")
    @Mapping(target = "totalPages", source = "totalPages")
    @Mapping(target = "first", source = "first")
    @Mapping(target = "last", source = "last")
    PageResponse<ProductDTO> toPageResponse(Pagination<Product> pagination);
}
