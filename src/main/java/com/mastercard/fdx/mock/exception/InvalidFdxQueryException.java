package com.mastercard.fdx.mock.exception;

import lombok.Getter;

@Getter
public class InvalidFdxQueryException extends RuntimeException {

    private final String code;

    public InvalidFdxQueryException(String code, String message) {
        super(message);
        this.code = code;
    }
}
