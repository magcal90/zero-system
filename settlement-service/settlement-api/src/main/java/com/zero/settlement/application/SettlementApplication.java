package com.zero.settlement.application;

@Deprecated(since = "SB4-UP", forRemoval = false)
public class SettlementApplication {

    public static void main(String[] args) {
        throw new IllegalStateException("Use settlement-service/settlement-boot module entrypoint instead of settlement-api.");
    }
}
