package com.mohamed.ordermanagement.controller;

import com.mohamed.ordermanagement.common.response.PageResponse;
import com.mohamed.ordermanagement.domain.order.Order;
import com.mohamed.ordermanagement.domain.pagination.Pagination;
import com.mohamed.ordermanagement.dto.request.CreateOrderDTO;
import com.mohamed.ordermanagement.dto.response.OrderDTO;
import com.mohamed.ordermanagement.mapper.OrderMapper;
import com.mohamed.ordermanagement.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;

    @PostMapping
    public ResponseEntity<OrderDTO> create(
            @Valid @RequestBody CreateOrderDTO request,
            Authentication authentication
    ) {
        Order order = orderService.create(authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toResponse(order));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderDTO>> findMyOrders(
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable,
            Authentication authentication
    ) {
        Pagination<Order> orders = orderService.findMyOrders(
                authentication.getName(),
                pageable
        );

        return ResponseEntity.ok(orderMapper.toPageResponse(orders));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDTO> findById(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        Order order = orderService.findById(
                authentication.getName(),
                isAdmin(authentication),
                id
        );

        return ResponseEntity.ok(orderMapper.toResponse(order));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderDTO> cancel(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        Order order = orderService.cancel(
                authentication.getName(),
                isAdmin(authentication),
                id
        );

        return ResponseEntity.ok(orderMapper.toResponse(order));
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
