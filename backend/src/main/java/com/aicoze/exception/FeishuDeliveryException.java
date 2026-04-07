package com.aicoze.exception;

public class FeishuDeliveryException extends RuntimeException {

    public FeishuDeliveryException(String message) {
        super(message);
    }

    public FeishuDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
