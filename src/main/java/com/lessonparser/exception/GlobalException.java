package com.lessonparser.exception;

import lombok.Getter;

@Getter
public class GlobalException extends RuntimeException {
    private final int code;

    public GlobalException(BusinessException businessException) {
        super(businessException.getMessage());
        this.code = businessException.getCode();
    }

    public GlobalException(int code, String message) {
        super(message);
        this.code = code;
    }
}
