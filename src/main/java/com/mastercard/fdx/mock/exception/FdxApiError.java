package com.mastercard.fdx.mock.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FdxApiError {

    private String code;
    private String message;
    private String debugMessage;
}
