package com.zero.wallet.application;

import com.zero.wallet.domain.application.service.MicrometerWalletMetricsRecorder;
import com.zero.wallet.domain.application.service.WalletMetricsRecorder;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WalletMetricsConfiguration {

    @Bean
    public WalletMetricsRecorder walletMetricsRecorder(MeterRegistry meterRegistry) {
        return new MicrometerWalletMetricsRecorder(meterRegistry);
    }
}
