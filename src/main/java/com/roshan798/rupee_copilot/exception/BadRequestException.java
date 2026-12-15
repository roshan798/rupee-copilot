package com.roshan798.rupee_copilot.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends BaseException {

    public BadRequestException(String message) {
        super(message, 400, HttpStatus.BAD_REQUEST);
    }

    public BadRequestException(String message, int errorCode) {
        super(message, errorCode, HttpStatus.BAD_REQUEST);
    }
}