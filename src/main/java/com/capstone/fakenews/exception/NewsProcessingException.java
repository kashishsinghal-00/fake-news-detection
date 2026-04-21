package com.capstone.fakenews.exception;

public class NewsProcessingException extends RuntimeException {
    public NewsProcessingException(String message) {
        super(message);
    }

    public NewsProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
