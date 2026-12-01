package com.campus.exception;

public class SlaEscalationException extends RuntimeException {
    public SlaEscalationException(String message) {
        super(message);
    }

    public SlaEscalationException(String message, Throwable cause) {
        super(message, cause);
    }
}
