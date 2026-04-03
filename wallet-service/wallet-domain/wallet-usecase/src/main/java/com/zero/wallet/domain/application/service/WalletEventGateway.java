package com.zero.wallet.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.ReceivableCreatedData;
import com.zero.common.domain.events.wallet.ReceivableReducedData;
import com.zero.common.domain.events.wallet.ReceivableSettledData;
import com.zero.common.domain.events.wallet.WalletRefundedData;

public interface WalletEventGateway {

    void publishWalletDebited(EventEnvelope<WalletDebitedData> envelope);

    void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope);

    void publishWalletRefunded(EventEnvelope<WalletRefundedData> envelope);

    void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope);

    default void publishReceivableCreated(EventEnvelope<ReceivableCreatedData> envelope) {
    }

    default void publishReceivableReduced(EventEnvelope<ReceivableReducedData> envelope) {
    }

    default void publishReceivableSettled(EventEnvelope<ReceivableSettledData> envelope) {
    }
}
