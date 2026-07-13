package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.CarryForwardResolutionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "settlement_carry_forward_instruction",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_settlement_carry_forward_instruction_business",
                columnNames = {"source_dividend_declaration_id", "pool_type"}))
class CarryForwardInstructionEntity {

    @Id
    @Column(name = "instruction_id", nullable = false)
    private String instructionId;

    @Column(name = "business_key", nullable = false, length = 512)
    private String businessKey;

    @Column(name = "source_dividend_declaration_id", nullable = false)
    private String sourceDividendDeclarationId;

    @Column(name = "source_race_id", nullable = false)
    private String sourceRaceId;

    @Column(name = "source_meeting_id", nullable = false)
    private String sourceMeetingId;

    @Column(name = "source_meeting_code", nullable = false)
    private String sourceMeetingCode;

    @Column(name = "source_zone", length = 128)
    private String sourceZone;

    @Column(name = "source_scheduled_start_time", nullable = false)
    private Instant sourceScheduledStartTime;

    @Column(name = "source_race_number", nullable = false)
    private int sourceRaceNumber;

    @Column(name = "pool_type", nullable = false, length = 64)
    private String poolType;

    @Column(name = "carry_forward_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal carryForwardAmount;

    @Column(name = "target_race_id")
    private String targetRaceId;

    @Column(name = "target_meeting_id")
    private String targetMeetingId;

    @Column(name = "target_zone", length = 128)
    private String targetZone;

    @Column(name = "target_pool_type", nullable = false, length = 64)
    private String targetPoolType;

    @Enumerated(EnumType.STRING)
    @Column(name = "resolution_status", nullable = false, length = 64)
    private CarryForwardResolutionStatus resolutionStatus;

    @Column(name = "resolution_reason", length = 1000)
    private String resolutionReason;

    @Column(name = "retryable", nullable = false)
    private boolean retryable;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    protected CarryForwardInstructionEntity() {
    }

    CarryForwardInstructionEntity(String instructionId,
                                  String businessKey,
                                  String sourceDividendDeclarationId,
                                  String sourceRaceId,
                                  String sourceMeetingId,
                                  String sourceMeetingCode,
                                  String sourceZone,
                                  Instant sourceScheduledStartTime,
                                  int sourceRaceNumber,
                                  String poolType,
                                  BigDecimal carryForwardAmount,
                                  String targetRaceId,
                                  String targetMeetingId,
                                  String targetZone,
                                  String targetPoolType,
                                  CarryForwardResolutionStatus resolutionStatus,
                                  String resolutionReason,
                                  boolean retryable,
                                  Instant resolvedAt,
                                  Instant createdAt,
                                  Instant updatedAt,
                                  Long version) {
        this.instructionId = instructionId;
        this.businessKey = businessKey;
        this.sourceDividendDeclarationId = sourceDividendDeclarationId;
        this.sourceRaceId = sourceRaceId;
        this.sourceMeetingId = sourceMeetingId;
        this.sourceMeetingCode = sourceMeetingCode;
        this.sourceZone = sourceZone;
        this.sourceScheduledStartTime = sourceScheduledStartTime;
        this.sourceRaceNumber = sourceRaceNumber;
        this.poolType = poolType;
        this.carryForwardAmount = carryForwardAmount;
        this.targetRaceId = targetRaceId;
        this.targetMeetingId = targetMeetingId;
        this.targetZone = targetZone;
        this.targetPoolType = targetPoolType;
        this.resolutionStatus = resolutionStatus;
        this.resolutionReason = resolutionReason;
        this.retryable = retryable;
        this.resolvedAt = resolvedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    void updateResolution(String targetRaceId,
                          String targetMeetingId,
                          String targetZone,
                          String targetPoolType,
                          CarryForwardResolutionStatus resolutionStatus,
                          String resolutionReason,
                          boolean retryable,
                          Instant resolvedAt,
                          Instant updatedAt) {
        this.targetRaceId = targetRaceId;
        this.targetMeetingId = targetMeetingId;
        this.targetZone = targetZone;
        this.targetPoolType = targetPoolType;
        this.resolutionStatus = resolutionStatus;
        this.resolutionReason = resolutionReason;
        this.retryable = retryable;
        this.resolvedAt = resolvedAt;
        this.updatedAt = updatedAt;
    }

    String getInstructionId() {
        return instructionId;
    }

    String getBusinessKey() {
        return businessKey;
    }

    String getSourceDividendDeclarationId() {
        return sourceDividendDeclarationId;
    }

    String getSourceRaceId() {
        return sourceRaceId;
    }

    String getSourceMeetingId() {
        return sourceMeetingId;
    }

    String getSourceMeetingCode() {
        return sourceMeetingCode;
    }

    String getSourceZone() {
        return sourceZone;
    }

    Instant getSourceScheduledStartTime() {
        return sourceScheduledStartTime;
    }

    int getSourceRaceNumber() {
        return sourceRaceNumber;
    }

    String getPoolType() {
        return poolType;
    }

    BigDecimal getCarryForwardAmount() {
        return carryForwardAmount;
    }

    String getTargetRaceId() {
        return targetRaceId;
    }

    String getTargetMeetingId() {
        return targetMeetingId;
    }

    String getTargetZone() {
        return targetZone;
    }

    String getTargetPoolType() {
        return targetPoolType;
    }

    CarryForwardResolutionStatus getResolutionStatus() {
        return resolutionStatus;
    }

    String getResolutionReason() {
        return resolutionReason;
    }

    boolean isRetryable() {
        return retryable;
    }

    Instant getResolvedAt() {
        return resolvedAt;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    Long getVersion() {
        return version;
    }
}
