package com.oyko.bank.infrastructure.bridge;

public class BridgeApiException extends RuntimeException {

    public BridgeApiException(String message) {
        super(message);
    }

    public BridgeApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
