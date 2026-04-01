package com.zero.wallet.application.web;

import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import com.zero.wallet.domain.core.WalletDuplicateReferenceException;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class WalletExceptionHandlerTest {

    private final WalletExceptionHandler handler = new WalletExceptionHandler();

    @Test
    void mapsWalletNotFoundTo404() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleNotFound(new WalletNotFoundException("wallet-404"));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().code()).isEqualTo("WALLET_NOT_FOUND");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void mapsInsufficientFundsTo422() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleInsufficientFunds(new WalletInsufficientFundsException("wallet-1", BigDecimal.ZERO, BigDecimal.TEN));

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(response.getBody().code()).isEqualTo("WALLET_INSUFFICIENT_FUNDS");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void mapsDuplicateReferenceTo409() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleDuplicateReference(new WalletDuplicateReferenceException("wallet-1", "ref-1"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().code()).isEqualTo("WALLET_DUPLICATE_REFERENCE");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void mapsAccountMismatchTo403() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleAccountMismatch(new WalletAccountMismatchException("wallet-1", "acct-2", "acct-1"));

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().code()).isEqualTo("WALLET_ACCOUNT_MISMATCH");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void mapsIllegalArgumentTo400() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleIllegalArgument(new IllegalArgumentException("bad request"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().code()).isEqualTo("INVALID_REQUEST");
        assertThat(response.getBody().message()).isNotNull();
        assertThat(response.getBody().timestamp()).isNotNull();
    }
}
