package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.common.response.PageResponse;
import com.mohamed.ordermanagement.domain.order.Order;
import com.mohamed.ordermanagement.domain.order.OrderItem;
import com.mohamed.ordermanagement.domain.pagination.Pagination;
import com.mohamed.ordermanagement.dto.response.OrderDTO;
import com.mohamed.ordermanagement.dto.response.OrderItemDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderMapper {

    @Mapping(target = "id", source = "id")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "totalAmount", source = "totalAmount")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "items", source = "items")
    OrderDTO toResponse(Order order);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "quantity", source = "quantity")
    @Mapping(target = "unitPrice", source = "unitPrice")
    @Mapping(target = "subtotal", source = "subtotal")
    OrderItemDTO toItemResponse(OrderItem orderItem);

    @Mapping(target = "content", source = "content")
    @Mapping(target = "page", source = "page")
    @Mapping(target = "size", source = "size")
    @Mapping(target = "totalElements", source = "totalElements")
    @Mapping(target = "totalPages", source = "totalPages")
    @Mapping(target = "first", source = "first")
    @Mapping(target = "last", source = "last")
    PageResponse<OrderDTO> toPageResponse(Pagination<Order> pagination);
}
