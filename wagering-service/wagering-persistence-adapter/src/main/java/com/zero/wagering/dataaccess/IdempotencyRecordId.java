package com.zero.wagering.dataaccess;

import java.io.Serial;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
class IdempotencyRecordId implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Column(name = "request_id", length = 64, nullable = false)
    private String requestId;

    @Column(name = "account_id", length = 64, nullable = false)
    private String accountId;

    protected IdempotencyRecordId() {
    }

    IdempotencyRecordId(String requestId, String accountId) {
        this.requestId = requestId;
        this.accountId = accountId;
    }

    String requestId() {
        return requestId;
    }

    String accountId() {
        return accountId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IdempotencyRecordId that = (IdempotencyRecordId) o;
        return Objects.equals(requestId, that.requestId) && Objects.equals(accountId, that.accountId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestId, accountId);
    }
}
