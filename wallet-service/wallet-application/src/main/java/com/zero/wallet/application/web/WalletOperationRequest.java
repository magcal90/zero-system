package com.zero.wallet.application.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record WalletOperationRequest(
        @NotNull
        @DecimalMin(value = "0.01", inclusive = true, message = "amount must be at least 0.01")
        BigDecimal amount,
        @NotBlank
        @Size(max = 128)
        String referenceId,
        @Size(max = 256)
        String reason,
        @Size(max = 128)
        String correlationId,
        @NotBlank
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter ISO code")
        String currency) {
}
