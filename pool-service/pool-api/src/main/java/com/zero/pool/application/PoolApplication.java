package com.zero.pool.application;

@Deprecated(since = "SB4-UP", forRemoval = false)
public class PoolApplication {

    public static void main(String[] args) {
        throw new IllegalStateException("Use pool-service/pool-boot module entrypoint instead of pool-api.");
    }
}
