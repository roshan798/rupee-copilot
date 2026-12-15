package com.roshan798.rupee_copilot.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends BaseException {

    public DuplicateResourceException(String message) {
        super(message, 409, HttpStatus.CONFLICT);
    }

    public DuplicateResourceException(String message, int errorCode) {
        super(message, errorCode, HttpStatus.CONFLICT);
    }
}