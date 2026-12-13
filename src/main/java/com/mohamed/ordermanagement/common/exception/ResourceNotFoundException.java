package com.mohamed.ordermanagement.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String resourceName) {
        super(resourceName + " not found", HttpStatus.NOT_FOUND);
    }
}
