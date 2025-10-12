package com.zero.wallet.application.web;

import com.zero.wallet.domain.application.service.CreditWalletCommand;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
import com.zero.wallet.domain.application.service.RefundWalletCommand;
import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import com.zero.wallet.domain.application.service.WalletOperationResult;
import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletRestController {

    private static final String DEFAULT_PAYOUT_REASON = "PAYOUT";

    private final WalletApplicationService walletApplicationService;
    private final WalletRepository walletRepository;

    public WalletRestController(WalletApplicationService walletApplicationService,
                                WalletRepository walletRepository) {
        this.walletApplicationService = walletApplicationService;
        this.walletRepository = walletRepository;
    }

    @PostMapping("/{walletId}/debits")
    public ResponseEntity<WalletOperationResponse> debit(@PathVariable String walletId,
                                                         @Valid @RequestBody WalletOperationRequest request,
                                                         @RequestHeader("X-Account-Id") String accountIdHeader,
                                                         @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader) {
        String correlationId = resolveCorrelationId(correlationIdHeader, request.correlationId());
        String accountId = requireAccountId(accountIdHeader);
        DebitWalletCommand command = new DebitWalletCommand(
                accountId,
                walletId,
                request.amount(),
                request.referenceId(),
                trimToNull(request.reason()),
                request.currency(),
                correlationId
        );
        WalletOperationResult result = walletApplicationService.debit(command);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(toResponse(result));
    }

    @PostMapping("/{walletId}/payouts")
    public ResponseEntity<WalletOperationResponse> payout(@PathVariable String walletId,
                                                          @Valid @RequestBody WalletOperationRequest request,
                                                          @RequestHeader("X-Account-Id") String accountIdHeader,
                                                          @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader) {
        String correlationId = resolveCorrelationId(correlationIdHeader, request.correlationId());
        String reason = StringUtils.hasText(request.reason()) ? request.reason() : DEFAULT_PAYOUT_REASON;
        CreditWalletCommand command = new CreditWalletCommand(
                requireAccountId(accountIdHeader),
                walletId,
                request.amount(),
                request.referenceId(),
                reason,
                request.currency(),
                correlationId
        );
        WalletOperationResult result = walletApplicationService.credit(command);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(toResponse(result));
    }

    @PostMapping("/{walletId}/refunds")
    public ResponseEntity<WalletOperationResponse> refund(@PathVariable String walletId,
                                                          @Valid @RequestBody WalletOperationRequest request,
                                                          @RequestHeader("X-Account-Id") String accountIdHeader,
                                                          @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader) {
        String correlationId = resolveCorrelationId(correlationIdHeader, request.correlationId());
        RefundWalletCommand command = new RefundWalletCommand(
                requireAccountId(accountIdHeader),
                walletId,
                request.amount(),
                request.referenceId(),
                trimToNull(request.reason()),
                request.currency(),
                correlationId
        );
        WalletOperationResult result = walletApplicationService.refund(command);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(toResponse(result));
    }

    @GetMapping("/{walletId}")
    public ResponseEntity<WalletDetailsResponse> getWallet(@PathVariable String walletId,
                                                           @RequestHeader("X-Account-Id") String accountIdHeader) {
        Wallet wallet = walletRepository.findByWalletId(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        String accountId = requireAccountId(accountIdHeader);
        if (!wallet.accountId().equals(accountId)) {
            throw new WalletAccountMismatchException(walletId, accountId, wallet.accountId());
        }
        return ResponseEntity.ok(toDetails(wallet));
    }

    private WalletOperationResponse toResponse(WalletOperationResult result) {
        return new WalletOperationResponse(
                result.walletId(),
                result.balance(),
                result.correlationId()
        );
    }

    private WalletDetailsResponse toDetails(Wallet wallet) {
        List<WalletDetailsResponse.WalletTransactionResponse> transactions = wallet.transactions().stream()
                .map(this::toTransaction)
                .collect(Collectors.toList());
        return new WalletDetailsResponse(
                wallet.walletId(),
                wallet.accountId(),
                wallet.currency(),
                wallet.balance(),
                transactions
        );
    }

    private WalletDetailsResponse.WalletTransactionResponse toTransaction(WalletTransaction transaction) {
        return new WalletDetailsResponse.WalletTransactionResponse(
                transaction.transactionId(),
                transaction.type().name(),
                transaction.amount(),
                transaction.balanceAfter(),
                transaction.referenceId(),
                transaction.reason(),
                transaction.occurredAt()
        );
    }

    private String resolveCorrelationId(String headerCorrelationId, String requestCorrelationId) {
        if (StringUtils.hasText(headerCorrelationId)) {
            return headerCorrelationId;
        }
        if (StringUtils.hasText(requestCorrelationId)) {
            return requestCorrelationId;
        }
        return null;
    }

    private String requireAccountId(String accountId) {
        if (!StringUtils.hasText(accountId)) {
            throw new IllegalArgumentException("X-Account-Id header is required");
        }
        return accountId;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
