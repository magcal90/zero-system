package com.zero.settlement.application.query;

public class SettlementNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SettlementNotFoundException(String message) {
        super(message);
    }
}
