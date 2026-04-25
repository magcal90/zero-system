package com.zero.onlinesale.application.api;

import com.zero.onlinesale.application.api.dto.OnlineSaleReceiptResponse;
import com.zero.onlinesale.application.api.dto.PlaceOnlineBetRequest;
import com.zero.onlinesale.application.service.OnlineSaleApplicationService;
import com.zero.onlinesale.domain.model.OnlineSaleReceipt;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/online-sales")
public class OnlineSaleController {

    private final OnlineSaleApplicationService onlineSaleApplicationService;

    public OnlineSaleController(OnlineSaleApplicationService onlineSaleApplicationService) {
        this.onlineSaleApplicationService = onlineSaleApplicationService;
    }

    @PostMapping("/bets")
    public ResponseEntity<OnlineSaleReceiptResponse> placeOnlineBet(
            @RequestHeader(name = "X-Request-Id", required = false) String requestIdHeader,
            @Valid @RequestBody PlaceOnlineBetRequest request) {
        OnlineSaleReceipt receipt = onlineSaleApplicationService.placeOnlineBet(request.toCommand(requestIdHeader));
        return ResponseEntity.status(HttpStatus.CREATED).body(OnlineSaleReceiptResponse.from(receipt));
    }

    @GetMapping("/bets/{saleId}")
    public OnlineSaleReceiptResponse getOnlineBet(@PathVariable UUID saleId) {
        OnlineSaleReceipt receipt = onlineSaleApplicationService.getOnlineBet(saleId);
        return OnlineSaleReceiptResponse.from(receipt);
    }

    @GetMapping("/traces/{correlationId}")
    public OnlineSaleReceiptResponse traceOnlineBet(@PathVariable String correlationId) {
        OnlineSaleReceipt receipt = onlineSaleApplicationService.getOnlineBetByCorrelationId(correlationId);
        return OnlineSaleReceiptResponse.from(receipt);
    }
}
