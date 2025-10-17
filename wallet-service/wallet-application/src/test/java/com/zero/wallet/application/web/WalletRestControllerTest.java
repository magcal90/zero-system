package com.zero.wallet.application.web;

import com.zero.wallet.domain.application.service.CreditWalletCommand;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
import com.zero.wallet.domain.application.service.RefundWalletCommand;
import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import com.zero.wallet.domain.application.service.WalletOperationResult;
import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import com.zero.wallet.domain.core.WalletTransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WalletRestControllerTest {

    private RecordingWalletApplicationService walletService;
    private InMemoryWalletRepository walletRepository;
    private WalletRestController controller;

    @BeforeEach
    void setUp() {
        walletService = new RecordingWalletApplicationService();
        walletRepository = new InMemoryWalletRepository();
        controller = new WalletRestController(walletService, walletRepository);
    }

    @Test
    void debitUsesHeaderCorrelationIdAndReturnsAcceptedResponse() {
        WalletOperationRequest request = new WalletOperationRequest(
                BigDecimal.TEN,
                "bet-123",
                "Bet placement",
                "corr-body",
                "HKD"
        );

        ResponseEntity<WalletOperationResponse> response = controller.debit("wallet-1", request, "acct-1", "corr-header");

        assertEquals(202, response.getStatusCode().value());
        assertEquals("wallet-1", response.getBody().walletId());
        assertEquals(BigDecimal.valueOf(90), response.getBody().balance());
        assertEquals("corr-header", response.getBody().correlationId());

        DebitWalletCommand recorded = walletService.lastDebitCommand;
        assertNotNull(recorded);
        assertEquals("acct-1", recorded.accountId());
        assertEquals("wallet-1", recorded.walletId());
        assertEquals(BigDecimal.TEN, recorded.amount());
        assertEquals("corr-header", recorded.correlationId());
        assertEquals("HKD", recorded.currency());
    }

    @Test
    void payoutDefaultsReasonWhenMissing() {
        WalletOperationRequest request = new WalletOperationRequest(
                BigDecimal.valueOf(42),
                "payout-1",
                null,
                null,
                "HKD"
        );

        ResponseEntity<WalletOperationResponse> response = controller.payout("wallet-9", request, "acct-9", null);

        assertEquals(202, response.getStatusCode().value());
        assertEquals("wallet-9", response.getBody().walletId());

        CreditWalletCommand recorded = walletService.lastCreditCommand;
        assertEquals("acct-9", recorded.accountId());
        assertEquals("PAYOUT", recorded.reason());
        assertEquals("HKD", recorded.currency());
    }

    @Test
    void refundPropagatesRequestCorrelationIdWhenHeaderMissing() {
        WalletOperationRequest request = new WalletOperationRequest(
                BigDecimal.ONE,
                "refund-1",
                "Scratched runner",
                "corr-request",
                "HKD"
        );

        ResponseEntity<WalletOperationResponse> response = controller.refund("wallet-7", request, "acct-7", null);

        assertEquals(202, response.getStatusCode().value());
        assertEquals("corr-request", response.getBody().correlationId());

        RefundWalletCommand recorded = walletService.lastRefundCommand;
        assertEquals("acct-7", recorded.accountId());
        assertEquals("corr-request", recorded.correlationId());
        assertEquals("HKD", recorded.currency());
    }

    @Test
    void getWalletReturnsWalletDetails() {
        Wallet wallet = Wallet.restore(
                "wallet-5",
                "account-5",
                "HKD",
                BigDecimal.valueOf(55),
                List.of(
                        WalletTransaction.restore(
                                "txn-1",
                                "bet-1",
                                WalletTransactionType.DEBIT,
                                BigDecimal.valueOf(10),
                                "Bet placed",
                                BigDecimal.valueOf(40),
                                Instant.parse("2025-01-01T10:15:30Z")
                        ),
                        WalletTransaction.restore(
                                "txn-2",
                                "payout-1",
                                WalletTransactionType.CREDIT,
                                BigDecimal.valueOf(15),
                                "Dividend",
                                BigDecimal.valueOf(55),
                                Instant.parse("2025-01-02T11:00:00Z")
                        )
                )
        );
        walletRepository.save(wallet);

        ResponseEntity<WalletDetailsResponse> response = controller.getWallet("wallet-5", "account-5");

        assertEquals(200, response.getStatusCode().value());
        WalletDetailsResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("account-5", body.accountId());
        assertEquals(0, body.balance().compareTo(BigDecimal.valueOf(55)));
        assertEquals(2, body.transactions().size());
        assertEquals("txn-1", body.transactions().get(0).transactionId());
    }

    @Test
    void getWalletRejectsAccountMismatch() {
        Wallet wallet = Wallet.restore(
                "wallet-6",
                "account-6",
                "HKD",
                BigDecimal.valueOf(10),
                List.of()
        );
        walletRepository.save(wallet);

        try {
            controller.getWallet("wallet-6", "account-other");
        } catch (WalletAccountMismatchException ex) {
            assertEquals("wallet-6", wallet.walletId());
            return;
        }
        throw new AssertionError("Expected WalletAccountMismatchException");
    }

    @Test
    void debitRejectsMissingAccountHeader() {
        WalletOperationRequest request = new WalletOperationRequest(
                BigDecimal.ONE,
                "ref-1",
                null,
                null,
                "HKD"
        );
        try {
            controller.debit("wallet-1", request, " ", null);
        } catch (IllegalArgumentException ex) {
            assertEquals("X-Account-Id header is required", ex.getMessage());
            return;
        }
        throw new AssertionError("Expected IllegalArgumentException");
    }

    private static final class RecordingWalletApplicationService extends WalletApplicationService {

        private DebitWalletCommand lastDebitCommand;
        private CreditWalletCommand lastCreditCommand;
        private RefundWalletCommand lastRefundCommand;

        private RecordingWalletApplicationService() {
            super(new NoopWalletRepository(), new NoopWalletEventGateway());
        }

        @Override
        public WalletOperationResult debit(DebitWalletCommand command) {
            this.lastDebitCommand = command;
            return new WalletOperationResult(command.walletId(), BigDecimal.valueOf(90), command.correlationId());
        }

        @Override
        public WalletOperationResult credit(CreditWalletCommand command) {
            this.lastCreditCommand = command;
            return new WalletOperationResult(command.walletId(), BigDecimal.valueOf(142), command.correlationId());
        }

        @Override
        public WalletOperationResult refund(RefundWalletCommand command) {
            this.lastRefundCommand = command;
            return new WalletOperationResult(command.walletId(), BigDecimal.valueOf(100), command.correlationId());
        }
    }

    private static final class InMemoryWalletRepository implements WalletRepository {

        private final Map<String, Wallet> storage = new HashMap<>();

        @Override
        public Optional<Wallet> findByWalletId(String walletId) {
            return Optional.ofNullable(storage.get(walletId));
        }

        @Override
        public void save(Wallet wallet) {
            storage.put(wallet.walletId(), wallet);
        }
    }

    private static final class NoopWalletRepository implements WalletRepository {

        @Override
        public Optional<Wallet> findByWalletId(String walletId) {
            return Optional.empty();
        }

        @Override
        public void save(Wallet wallet) {
            // no-op
        }
    }

    private static final class NoopWalletEventGateway implements WalletEventGateway {

        @Override
        public void publishWalletDebited(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitedData> envelope) {
        }

        @Override
        public void publishWalletCredited(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletCreditedData> envelope) {
        }

        @Override
        public void publishWalletRefunded(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletRefundedData> envelope) {
        }

        @Override
        public void publishWalletDebitFailed(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitFailedData> envelope) {
        }
    }
}
