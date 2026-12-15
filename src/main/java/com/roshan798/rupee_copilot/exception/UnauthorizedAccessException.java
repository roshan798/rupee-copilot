package com.roshan798.rupee_copilot.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedAccessException extends BaseException {

    public UnauthorizedAccessException(String message) {
        super(message, 403, HttpStatus.FORBIDDEN);
    }

    public UnauthorizedAccessException(String message, int errorCode) {
        super(message, errorCode, HttpStatus.FORBIDDEN);
    }
}