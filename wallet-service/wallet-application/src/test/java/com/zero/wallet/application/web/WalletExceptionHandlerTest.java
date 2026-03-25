package com.zero.wallet.application.web;

import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import com.zero.wallet.domain.core.WalletDuplicateReferenceException;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WalletExceptionHandlerTest {

    private final WalletExceptionHandler handler = new WalletExceptionHandler();

    @Test
    void mapsWalletNotFoundTo404() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleNotFound(new WalletNotFoundException("wallet-404"));

        assertEquals(404, response.getStatusCode().value());
        assertEquals("WALLET_NOT_FOUND", response.getBody().code());
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void mapsInsufficientFundsTo422() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleInsufficientFunds(new WalletInsufficientFundsException("wallet-1", BigDecimal.ZERO, BigDecimal.TEN));

        assertEquals(422, response.getStatusCode().value());
        assertEquals("WALLET_INSUFFICIENT_FUNDS", response.getBody().code());
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void mapsDuplicateReferenceTo409() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleDuplicateReference(new WalletDuplicateReferenceException("wallet-1", "ref-1"));

        assertEquals(409, response.getStatusCode().value());
        assertEquals("WALLET_DUPLICATE_REFERENCE", response.getBody().code());
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void mapsAccountMismatchTo403() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleAccountMismatch(new WalletAccountMismatchException("wallet-1", "acct-2", "acct-1"));

        assertEquals(403, response.getStatusCode().value());
        assertEquals("WALLET_ACCOUNT_MISMATCH", response.getBody().code());
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void mapsIllegalArgumentTo400() {
        ResponseEntity<WalletExceptionHandler.ErrorResponse> response =
                handler.handleIllegalArgument(new IllegalArgumentException("bad request"));

        assertEquals(400, response.getStatusCode().value());
        assertEquals("INVALID_REQUEST", response.getBody().code());
        assertNotNull(response.getBody().message());
        assertNotNull(response.getBody().timestamp());
    }
}
