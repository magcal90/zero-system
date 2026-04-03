package com.zero.event.application.port.output;

import com.zero.event.domain.event.RaceDomainEvent;

import java.util.List;

/**
 * Outbound port responsible for publishing domain events to the messaging layer.
 */
public interface RaceEventPublisher {
    void publishAll(List<RaceDomainEvent> events);
}
