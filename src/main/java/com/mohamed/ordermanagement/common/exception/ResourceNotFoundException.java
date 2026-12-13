package com.mohamed.ordermanagement.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String resourceName, Object id) {
        super(resourceName + " not found with id " + id, HttpStatus.NOT_FOUND);
    }
}
