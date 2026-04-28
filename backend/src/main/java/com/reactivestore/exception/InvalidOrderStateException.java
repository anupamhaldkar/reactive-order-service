package com.reactivestore.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidOrderStateException extends RuntimeException {

    public InvalidOrderStateException(String message) {
        super(message);
    }

    public InvalidOrderStateException(String currentStatus, String targetStatus) {
        super(String.format("Cannot transition order from '%s' to '%s'", currentStatus, targetStatus));
    }
}
