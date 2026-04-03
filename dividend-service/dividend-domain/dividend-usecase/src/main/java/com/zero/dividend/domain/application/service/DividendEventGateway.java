package com.zero.dividend.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;

/**
 * Outbound port for publishing dividend-related events.
 */
public interface DividendEventGateway {

    void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope);
}
