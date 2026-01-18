package com.ledgerlite.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Infrastructure and system exceptions
 */
public class ServiceUnavailableException extends BusinessException {
    public ServiceUnavailableException(String serviceName) {
        super("SERVICE_UNAVAILABLE",
              "Service temporarily unavailable: " + serviceName,
              HttpStatus.SERVICE_UNAVAILABLE);
        withDetail("serviceName", serviceName);
    }
    
    public ServiceUnavailableException(String serviceName, Throwable cause) {
        super("SERVICE_UNAVAILABLE",
              "Service temporarily unavailable: " + serviceName,
              HttpStatus.SERVICE_UNAVAILABLE,
              cause);
        withDetail("serviceName", serviceName);
        if (cause != null) {
            withDetail("cause", cause.getMessage());
        }
    }
}

class ExternalServiceException extends BusinessException {
    public ExternalServiceException(String serviceName, String operation, Throwable cause) {
        super("EXTERNAL_SERVICE_ERROR",
              String.format("External service error: %s failed during %s", serviceName, operation),
              HttpStatus.BAD_GATEWAY,
              cause);
        withDetail("serviceName", serviceName);
        withDetail("operation", operation);
        if (cause != null) {
            withDetail("cause", cause.getMessage());
        }
    }
}

class ConfigurationException extends BusinessException {
    public ConfigurationException(String configKey, String reason) {
        super("CONFIGURATION_ERROR",
              String.format("Configuration error for '%s': %s", configKey, reason),
              HttpStatus.INTERNAL_SERVER_ERROR);
        withDetail("configKey", configKey);
        withDetail("reason", reason);
    }
}

class ValidationException extends BusinessException {
    public ValidationException(String message) {
        super("VALIDATION_FAILED",
              message,
              HttpStatus.BAD_REQUEST);
    }
    
    public ValidationException(String field, String message) {
        super("VALIDATION_FAILED",
              String.format("Validation failed for field '%s': %s", field, message),
              HttpStatus.BAD_REQUEST);
        withDetail("field", field);
    }
}
