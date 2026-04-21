package com.zero.settlement.application.query;

import java.io.Serial;

public class SettlementNotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public SettlementNotFoundException(String message) {
        super(message);
    }
}
