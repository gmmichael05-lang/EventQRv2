package com.eventqr.core.common;

import java.util.Map;
import org.springframework.http.HttpStatus;

/** A rejection the caller can act on: states the reason and the next step (NFR-USA-M03). */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final String nextStep;
    private final Map<String, String> fieldErrors;

    public ApiException(HttpStatus status, String code, String message, String nextStep) {
        this(status, code, message, nextStep, Map.of());
    }

    public ApiException(HttpStatus status, String code, String message, String nextStep,
                        Map<String, String> fieldErrors) {
        super(message);
        this.status = status;
        this.code = code;
        this.nextStep = nextStep;
        this.fieldErrors = fieldErrors;
    }

    public static ApiException notFound(String code, String message, String nextStep) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message, nextStep);
    }

    public static ApiException forbidden(String code, String message, String nextStep) {
        return new ApiException(HttpStatus.FORBIDDEN, code, message, nextStep);
    }

    public static ApiException conflict(String code, String message, String nextStep) {
        return new ApiException(HttpStatus.CONFLICT, code, message, nextStep);
    }

    public static ApiException badRequest(String code, String message, String nextStep) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message, nextStep);
    }

    public static ApiException invalidField(String field, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message,
                "Correct the marked field and try again.", Map.of(field, message));
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String nextStep() {
        return nextStep;
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
