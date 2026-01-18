package com.ledgerlite.common.exception;

import org.springframework.http.HttpStatus;

import java.util.HashMap;
import java.util.Map;

/**
 * Base class for all business exceptions in the Ledgerlite system.
 * Provides structured error information including error codes, HTTP status,
 * and additional contextual details.
 */
public abstract class BusinessException extends RuntimeException {
    
    private final String errorCode;
    private final HttpStatus httpStatus;
    private final Map<String, Object> details;

    /**
     * Creates a new business exception.
     *
     * @param errorCode Machine-readable error code (e.g., "ACCOUNT_NOT_FOUND")
     * @param message Human-readable error message
     * @param httpStatus HTTP status code to return to clients
     */
    protected BusinessException(String errorCode, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
        this.details = new HashMap<>();
    }

    /**
     * Creates a new business exception with a cause.
     */
    protected BusinessException(String errorCode, String message, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
        this.details = new HashMap<>();
    }

    /**
     * Adds contextual detail to this exception.
     * Useful for including IDs, values, or other diagnostic information.
     *
     * @param key Detail key
     * @param value Detail value
     * @return this exception (for fluent chaining)
     */
    public BusinessException withDetail(String key, Object value) {
        this.details.put(key, value);
        return this;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public Map<String, Object> getDetails() {
        return new HashMap<>(details);
    }
}
