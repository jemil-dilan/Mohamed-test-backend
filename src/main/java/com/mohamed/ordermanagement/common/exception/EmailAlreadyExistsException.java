package com.mohamed.ordermanagement.common.exception;

import org.springframework.http.HttpStatus;

public class EmailAlreadyExistsException extends BusinessException {

    public EmailAlreadyExistsException() {
        super("Email is already registered", HttpStatus.CONFLICT);
    }
}
