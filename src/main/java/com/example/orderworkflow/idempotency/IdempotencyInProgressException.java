package com.example.orderworkflow.idempotency;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class IdempotencyInProgressException extends RuntimeException {
    public IdempotencyInProgressException() {
        super("An identical request is already being processed; retry with the same Idempotency-Key.");
    }
}
