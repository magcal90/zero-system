package com.zero.dividend.application;

@Deprecated(since = "SB4-UP", forRemoval = false)
public class DividendApplication {

    public static void main(String[] args) {
        throw new IllegalStateException("Use dividend-service/dividend-boot module entrypoint instead of dividend-api.");
    }
}
