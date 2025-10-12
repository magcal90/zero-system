package com.zero.common.application.grpc;

import io.grpc.ManagedChannel;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration exposing reusable gRPC channel beans.
 */
@Configuration
@EnableConfigurationProperties(GrpcClientProperties.class)
public class GrpcClientConfiguration {

    @Bean
    public GrpcChannelFactory grpcChannelFactory() {
        return new GrpcChannelFactory();
    }

    @Bean
    public ManagedChannel bettingChannel(GrpcChannelFactory factory, GrpcClientProperties properties) {
        GrpcClientProperties.Endpoint endpoint = properties.getEndpoints().get("betting");
        String target = endpoint != null && endpoint.getTarget() != null ? endpoint.getTarget() : "localhost:50051";
        boolean retry = endpoint != null && endpoint.isEnableRetry();
        return factory.create(target, retry);
    }
}
