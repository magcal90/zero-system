package com.zero.wallet.domain.application.service;

public interface WalletAdjustmentProcessingRepository {

    boolean isProcessed(String adjustmentIdentity);

    void markProcessed(String adjustmentIdentity, String walletId, String adjustmentEventId);
}

