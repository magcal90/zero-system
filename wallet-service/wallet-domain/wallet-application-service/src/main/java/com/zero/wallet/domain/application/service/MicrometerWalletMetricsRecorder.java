package com.zero.wallet.domain.application.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * Micrometer-backed metrics recorder for wallet command handling.
 */
public class MicrometerWalletMetricsRecorder implements WalletMetricsRecorder {

    private static final String OUTCOME_TAG = "outcome";
    private static final String REASON_TAG = "reason";

    private final MeterRegistry registry;

    public MicrometerWalletMetricsRecorder(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry must not be null");
    }

    @Override
    public void recordDebitSuccess(String walletId, BigDecimal amount, long durationNanos) {
        recordDebit("success", walletId, amount, durationNanos, "NONE");
    }

    @Override
    public void recordDebitFailure(String walletId, BigDecimal amount, String reason, long durationNanos) {
        recordDebit("failure", walletId, amount, durationNanos, reason);
    }

    @Override
    public void recordDebitDuplicate(String walletId, String referenceId) {
        Counter.builder("wallet.debit.duplicate.count")
                .tag("walletId", safe(walletId))
                .register(registry)
                .increment();
    }

    @Override
    public void recordRefundSuccess(String walletId, BigDecimal amount, long durationNanos) {
        recordRefund("success", walletId, amount, durationNanos, "NONE");
    }

    @Override
    public void recordRefundFailure(String walletId, BigDecimal amount, String reason, long durationNanos) {
        recordRefund("failure", walletId, amount, durationNanos, reason);
    }

    @Override
    public void recordRefundDuplicate(String walletId, String referenceId) {
        Counter.builder("wallet.refund.duplicate.count")
                .tag("walletId", safe(walletId))
                .register(registry)
                .increment();
    }

    private void recordDebit(String outcome, String walletId, BigDecimal amount, long durationNanos, String reason) {
        record("wallet.debit", outcome, walletId, amount, durationNanos, reason);
    }

    private void recordRefund(String outcome, String walletId, BigDecimal amount, long durationNanos, String reason) {
        record("wallet.refund", outcome, walletId, amount, durationNanos, reason);
    }

    private void record(String metricPrefix,
                        String outcome,
                        String walletId,
                        BigDecimal amount,
                        long durationNanos,
                        String reason) {
        Counter.builder(metricPrefix + ".count")
                .tag(OUTCOME_TAG, outcome)
                .tag(REASON_TAG, safe(reason))
                .tag("walletId", safe(walletId))
                .register(registry)
                .increment();

        if (amount != null) {
            DistributionSummary.builder(metricPrefix + ".amount")
                    .tag(OUTCOME_TAG, outcome)
                    .tag(REASON_TAG, safe(reason))
                    .tag("walletId", safe(walletId))
                    .register(registry)
                    .record(amount.doubleValue());
        }

        if (durationNanos > 0) {
            Timer.builder(metricPrefix + ".latency")
                    .tag(OUTCOME_TAG, outcome)
                    .tag(REASON_TAG, safe(reason))
                    .tag("walletId", safe(walletId))
                    .register(registry)
                    .record(Duration.ofNanos(durationNanos));
        }
    }

    private String safe(String value) {
        return value == null ? "UNKNOWN" : value;
    }
}
