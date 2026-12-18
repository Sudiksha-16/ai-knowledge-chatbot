package com.example.knowledgechatbot.exception;

public class LlmServiceException extends RuntimeException {

    private final boolean serviceUnavailable;

    public LlmServiceException(String message, Throwable cause, boolean serviceUnavailable) {
        super(message, cause);
        this.serviceUnavailable = serviceUnavailable;
    }

    public LlmServiceException(String message, boolean serviceUnavailable) {
        super(message);
        this.serviceUnavailable = serviceUnavailable;
    }

    public boolean isServiceUnavailable() {
        return serviceUnavailable;
    }
}
