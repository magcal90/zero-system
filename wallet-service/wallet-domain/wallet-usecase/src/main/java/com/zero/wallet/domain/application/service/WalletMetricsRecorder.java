package com.zero.wallet.domain.application.service;

import java.math.BigDecimal;

/**
 * Abstraction for recording wallet telemetry without coupling the domain service to a specific metrics library.
 */
public interface WalletMetricsRecorder {

    WalletMetricsRecorder NOOP = new WalletMetricsRecorder() {
        @Override
        public void recordDebitSuccess(String walletId, BigDecimal amount, long durationNanos) {
        }

        @Override
        public void recordDebitFailure(String walletId, BigDecimal amount, String reason, long durationNanos) {
        }

        @Override
        public void recordDebitDuplicate(String walletId, String referenceId) {
        }

        @Override
        public void recordRefundSuccess(String walletId, BigDecimal amount, long durationNanos) {
        }

        @Override
        public void recordRefundFailure(String walletId, BigDecimal amount, String reason, long durationNanos) {
        }

        @Override
        public void recordRefundDuplicate(String walletId, String referenceId) {
        }
    };

    void recordDebitSuccess(String walletId, BigDecimal amount, long durationNanos);

    void recordDebitFailure(String walletId, BigDecimal amount, String reason, long durationNanos);

    void recordDebitDuplicate(String walletId, String referenceId);

    void recordRefundSuccess(String walletId, BigDecimal amount, long durationNanos);

    void recordRefundFailure(String walletId, BigDecimal amount, String reason, long durationNanos);

    void recordRefundDuplicate(String walletId, String referenceId);
}
