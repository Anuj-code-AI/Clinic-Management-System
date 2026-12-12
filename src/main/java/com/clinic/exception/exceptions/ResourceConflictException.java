package com.clinic.exception.exceptions;

import org.springframework.http.HttpStatus;

public class ResourceConflictException extends ApiException {
    public ResourceConflictException(String message) {
        super(HttpStatus.CONFLICT,"RESOURCE_CONFLICT",message);
    }
}