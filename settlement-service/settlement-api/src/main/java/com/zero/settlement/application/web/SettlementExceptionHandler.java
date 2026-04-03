package com.zero.settlement.application.web;

import com.zero.settlement.application.query.SettlementNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice(basePackageClasses = SettlementQueryController.class)
class SettlementExceptionHandler {

    @ExceptionHandler(SettlementNotFoundException.class)
    ResponseEntity<ErrorResponse> handleNotFound(SettlementNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("SETTLEMENT_NOT_FOUND", ex.getMessage(), Instant.now()));
    }

    record ErrorResponse(String code, String message, Instant timestamp) {
    }
}
