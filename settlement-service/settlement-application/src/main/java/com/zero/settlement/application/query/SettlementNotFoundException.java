package com.zero.settlement.application.query;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class SettlementNotFoundException extends RuntimeException {

    SettlementNotFoundException(String message) {
        super(message);
    }
}
