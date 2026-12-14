package com.clinic.exception.exceptions;

import org.springframework.http.HttpStatus;

public class TwilioDeliveryException extends ApiException {
    public TwilioDeliveryException(String message) {
        super(HttpStatus.REQUEST_TIMEOUT, "REQUEST_TIMEOUT", message);
    }
}
