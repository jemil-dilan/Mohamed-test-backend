package com.mohamed.ordermanagement.common.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends BusinessException {

    public InsufficientStockException(String productName, int available, int requested) {
        super(
                "Insufficient stock for product " + productName
                        + " (requested " + requested
                        + ", available " + available + ")",
                HttpStatus.CONFLICT
        );
    }
}
