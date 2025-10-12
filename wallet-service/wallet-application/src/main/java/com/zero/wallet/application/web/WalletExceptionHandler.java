package com.zero.wallet.application.web;

import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import com.zero.wallet.domain.core.WalletDuplicateReferenceException;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackageClasses = WalletRestController.class)
public class WalletExceptionHandler {

    @ExceptionHandler(WalletNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(WalletNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("WALLET_NOT_FOUND", ex.getMessage()));
    }

    @ExceptionHandler(WalletInsufficientFundsException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientFunds(WalletInsufficientFundsException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(new ErrorResponse("WALLET_INSUFFICIENT_FUNDS", ex.getMessage()));
    }

    @ExceptionHandler(WalletAccountMismatchException.class)
    public ResponseEntity<ErrorResponse> handleAccountMismatch(WalletAccountMismatchException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse("WALLET_ACCOUNT_MISMATCH", ex.getMessage()));
    }

    @ExceptionHandler(WalletDuplicateReferenceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateReference(WalletDuplicateReferenceException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("WALLET_DUPLICATE_REFERENCE", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("INVALID_REQUEST", ex.getMessage()));
    }

    public record ErrorResponse(String code, String message) {
    }
}
