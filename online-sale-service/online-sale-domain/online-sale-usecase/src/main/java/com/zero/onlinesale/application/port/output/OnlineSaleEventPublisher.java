package com.zero.onlinesale.application.port.output;

import com.zero.onlinesale.domain.model.OnlineSaleReceipt;

public interface OnlineSaleEventPublisher {

    void publishSubmitted(OnlineSaleReceipt receipt);
}
