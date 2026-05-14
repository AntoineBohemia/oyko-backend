package com.oyko.shared.exception;

public class TooManyRequestsException extends BusinessException {

    public TooManyRequestsException(String code, String message) {
        super(code, message);
    }
}
