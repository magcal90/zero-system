package com.zero.common.dataaccess.outbox;

/**
 * Status flags for transactional outbox records.
 */
public enum OutboxMessageStatus {
    NEW,
    PUBLISHED,
    FAILED
}
