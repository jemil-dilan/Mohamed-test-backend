package com.mohamed.ordermanagement.controller;

import com.mohamed.ordermanagement.domain.order.Order;
import com.mohamed.ordermanagement.dto.request.CreateOrderDTO;
import com.mohamed.ordermanagement.dto.response.OrderDTO;
import com.mohamed.ordermanagement.mapper.OrderMapper;
import com.mohamed.ordermanagement.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
