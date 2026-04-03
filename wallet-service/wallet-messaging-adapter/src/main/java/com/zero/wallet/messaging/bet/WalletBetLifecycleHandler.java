package com.zero.wallet.messaging.bet;

import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;

/**
 * Hook for wallet components that need to react to bet registration lifecycle events.
 */
public interface WalletBetLifecycleHandler {

    WalletBetLifecycleHandler NOOP = new WalletBetLifecycleHandler() {
        @Override
        public void onBetRegistered(BetRegisteredData betRegistered) {
        }

        @Override
        public void onBetRejected(BetRejectedData betRejected) {
        }
    };

    void onBetRegistered(BetRegisteredData betRegistered);

    void onBetRejected(BetRejectedData betRejected);
}
