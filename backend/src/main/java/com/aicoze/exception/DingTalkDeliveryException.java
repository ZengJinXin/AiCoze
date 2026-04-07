package com.aicoze.exception;

public class DingTalkDeliveryException extends RuntimeException {

    public DingTalkDeliveryException(String message) {
        super(message);
    }

    public DingTalkDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
