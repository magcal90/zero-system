package com.zero.common.application.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

/**
 * Builds gRPC channels given the shared configuration properties.
 */
public class GrpcChannelFactory {

    public ManagedChannel create(String target, boolean enableRetry) {
        ManagedChannelBuilder<?> builder = ManagedChannelBuilder
            .forTarget(target)
            .usePlaintext(); // TLS wiring to be added with full config.
        if (enableRetry) {
            builder.enableRetry();
        }
        return builder.build();
    }
}
