package com.zero.wagering.application;

@Deprecated(since = "SB4-UP", forRemoval = false)
public class WageringApplication {

    public static void main(String[] args) {
        throw new IllegalStateException("Use wagering-service/wagering-boot module entrypoint instead of wagering-api.");
    }
}
