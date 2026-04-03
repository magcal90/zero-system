package com.zero.wallet.messaging.bet;

import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default implementation that simply logs bet lifecycle events for observability.
 */
@Component
class LoggingWalletBetLifecycleHandler implements WalletBetLifecycleHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingWalletBetLifecycleHandler.class);

    @Override
    public void onBetRegistered(BetRegisteredData betRegistered) {
        LOGGER.debug("Bet registered for wallet: betId={}, accountId={}, poolId={}",
                betRegistered.betId(), betRegistered.accountId(), betRegistered.poolId());
    }

    @Override
    public void onBetRejected(BetRejectedData betRejected) {
        LOGGER.debug("Bet rejected for wallet: betId={}, accountId={}, reason={}", betRejected.betId(),
                betRejected.accountId(), betRejected.reason());
    }
}
