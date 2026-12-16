package com.mastercard.fdx.mock.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class FdxResourceException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public FdxResourceException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
