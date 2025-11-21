package com.zero.wallet.application.web;

import java.util.List;

public record WalletTransactionsResponse(PageMetadata page,
                                         List<WalletDetailsResponse.WalletTransactionResponse> transactions) {

    public record PageMetadata(int page, int size, int totalElements, boolean hasNext) {
    }
}
