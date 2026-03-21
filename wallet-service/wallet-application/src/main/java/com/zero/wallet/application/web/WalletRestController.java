package com.zero.wallet.application.web;

import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletRestController {

    private static final int MAX_PAGE_SIZE = 100;

    private final WalletRepository walletRepository;

    public WalletRestController(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @GetMapping("/{walletId}")
    public ResponseEntity<WalletDetailsResponse> getWallet(@PathVariable String walletId,
                                                           @RequestHeader("X-Account-Id") String accountIdHeader) {
        Wallet wallet = walletRepository.findByWalletId(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        requireAccountMatch(wallet, accountIdHeader);
        List<WalletDetailsResponse.WalletTransactionResponse> transactions = wallet.transactions().stream()
                .sorted(Comparator.comparing(WalletTransaction::occurredAt))
                .map(this::toTransactionResponse)
                .toList();
        WalletDetailsResponse response = new WalletDetailsResponse(
                wallet.walletId(),
                wallet.accountId(),
                wallet.currency(),
                wallet.balance(),
                transactions
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{walletId}/transactions")
    public ResponseEntity<WalletTransactionsResponse> getTransactions(@PathVariable String walletId,
                                                                      @RequestHeader("X-Account-Id") String accountIdHeader,
                                                                      @RequestParam(name = "page", defaultValue = "0") int page,
                                                                      @RequestParam(name = "size", defaultValue = "20") int size) {
        Wallet wallet = walletRepository.findByWalletId(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        requireAccountMatch(wallet, accountIdHeader);
        int normalizedPage = Math.max(0, page);
        int pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, size));
        List<WalletTransaction> sorted = wallet.transactions().stream()
                .sorted(Comparator.comparing(WalletTransaction::occurredAt).reversed())
                .toList();
        int fromIndex = Math.min(normalizedPage * pageSize, sorted.size());
        int toIndex = Math.min(fromIndex + pageSize, sorted.size());
        List<WalletDetailsResponse.WalletTransactionResponse> content = sorted.subList(fromIndex, toIndex).stream()
                .map(this::toTransactionResponse)
                .toList();
        boolean hasNext = toIndex < sorted.size();
        WalletTransactionsResponse response = new WalletTransactionsResponse(
                new WalletTransactionsResponse.PageMetadata(normalizedPage, pageSize, sorted.size(), hasNext),
                content
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/accounts/{accountId}/transactions")
    public ResponseEntity<WalletTransactionsResponse> getAccountTransactions(@PathVariable String accountId,
                                                                              @RequestParam(name = "page", defaultValue = "0") int page,
                                                                              @RequestParam(name = "size", defaultValue = "20") int size) {
        Wallet wallet = walletRepository.findByAccountId(accountId)
                .orElseThrow(() -> new WalletNotFoundException("account:" + accountId));
        int normalizedPage = Math.max(0, page);
        int pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, size));
        List<WalletTransaction> sorted = wallet.transactions().stream()
                .sorted(Comparator.comparing(WalletTransaction::occurredAt).reversed())
                .toList();
        int fromIndex = Math.min(normalizedPage * pageSize, sorted.size());
        int toIndex = Math.min(fromIndex + pageSize, sorted.size());
        List<WalletDetailsResponse.WalletTransactionResponse> content = sorted.subList(fromIndex, toIndex).stream()
                .map(this::toTransactionResponse)
                .toList();
        boolean hasNext = toIndex < sorted.size();
        WalletTransactionsResponse response = new WalletTransactionsResponse(
                new WalletTransactionsResponse.PageMetadata(normalizedPage, pageSize, sorted.size(), hasNext),
                content
        );
        return ResponseEntity.ok(response);
    }

    private WalletDetailsResponse.WalletTransactionResponse toTransactionResponse(WalletTransaction txn) {
        return new WalletDetailsResponse.WalletTransactionResponse(
                txn.transactionId(),
                txn.type().name(),
                txn.amount(),
                txn.balanceAfter(),
                txn.referenceId(),
                txn.reason(),
                txn.occurredAt()
        );
    }

    private void requireAccountMatch(Wallet wallet, String accountHeader) {
        String accountId = requireAccountId(accountHeader);
        if (!wallet.accountId().equals(accountId)) {
            throw new WalletAccountMismatchException(wallet.walletId(), accountId, wallet.accountId());
        }
    }

    private String requireAccountId(String accountIdHeader) {
        if (!StringUtils.hasText(accountIdHeader)) {
            throw new IllegalArgumentException("X-Account-Id header is required");
        }
        return accountIdHeader.trim();
    }
}
