package com.mohamed.ordermanagement.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemDTO(
        UUID productId,
        String productName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal
) {
}
