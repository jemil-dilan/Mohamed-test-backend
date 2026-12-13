package com.mohamed.ordermanagement.common.exception;

import org.springframework.http.HttpStatus;

public class PasswordMismatchException extends BusinessException {

    public PasswordMismatchException() {
        super("Password and confirmation do not match", HttpStatus.BAD_REQUEST);
    }
}
