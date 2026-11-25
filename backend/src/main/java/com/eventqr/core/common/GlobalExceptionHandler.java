package com.eventqr.core.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorResponse> api(ApiException e) {
        return body(e.status(), e.code(), e.getMessage(), e.nextStep(), e.fieldErrors());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> invalid(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        String message = fields.values().stream().findFirst().orElse("Some fields are not valid.");
        return body(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message,
                "Correct the marked fields and try again.", fields);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            ServletRequestBindingException.class})
    ResponseEntity<ErrorResponse> unreadable(Exception e) {
        return body(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "The request could not be read.",
                "Check the values and try again.", Map.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorResponse> tooLarge(MaxUploadSizeExceededException e) {
        return body(HttpStatus.BAD_REQUEST, "FILE_TOO_LARGE", "The file is larger than 10 MB.",
                "Choose a smaller file.", Map.of());
    }

    /** Unique keys are the last line against two requests arriving together. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ErrorResponse> duplicate(DataIntegrityViolationException e) {
        log.info("Constraint rejected a write: {}", e.getMostSpecificCause().getMessage());
        return body(HttpStatus.CONFLICT, "ALREADY_RECORDED", "This was already recorded.",
                "Refresh to see the current state.", Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorResponse> denied(AccessDeniedException e) {
        return body(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Your account cannot do this.",
                "Sign in with an account that has access.", Map.of());
    }

    @ExceptionHandler({NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ErrorResponse> noRoute(Exception e) {
        HttpStatus status = e instanceof NoResourceFoundException ? HttpStatus.NOT_FOUND
                : e instanceof HttpMediaTypeNotSupportedException ? HttpStatus.UNSUPPORTED_MEDIA_TYPE
                : HttpStatus.METHOD_NOT_ALLOWED;
        return body(status, "NO_SUCH_ADDRESS", "This address does not exist.", "Check the app version.", Map.of());
    }

    @ExceptionHandler(ErrorResponseException.class)
    ResponseEntity<ErrorResponse> framework(ErrorResponseException e) {
        return body(HttpStatus.valueOf(e.getStatusCode().value()), "REQUEST_REJECTED",
                "The request was rejected.", "Check the values and try again.", Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> unexpected(Exception e) {
        log.error("Unexpected error", e);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "SERVER_ERROR", "Something went wrong. Nothing was saved.",
                "Try again in a moment.", Map.of());
    }

    private static ResponseEntity<ErrorResponse> body(HttpStatus status, String code, String message, String next,
                                                      Map<String, String> fields) {
        return ResponseEntity.status(status).body(new ErrorResponse(code, message, next, fields));
    }
}
