package com.subsidy.platform.treasury.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * DTO summarizing the outcome of a bank clearing return ingestion batch.
 * Lead Author: Yash Shrimali (Group 2 Lead System Architect & Sole Developer)
 */
public class BankSettlementResultDto {
    private String batchMessageId;
    private int totalRecords;
    private int settledCount;
    private BigDecimal settledVolume;
    private int rejectedCount;
    private BigDecimal rejectedVolume;
    private boolean rollbackExecuted;
    private long auditLedgerBlockHeight;
    private Instant processedAt;
    private String statusSummary;
    private List<BankSettlementReturnDto> processedReturns;

    public BankSettlementResultDto() {}

    public BankSettlementResultDto(String batchMessageId, int totalRecords, int settledCount,
                                   BigDecimal settledVolume, int rejectedCount, BigDecimal rejectedVolume,
                                   boolean rollbackExecuted, long auditLedgerBlockHeight,
                                   Instant processedAt, String statusSummary,
                                   List<BankSettlementReturnDto> processedReturns) {
        this.batchMessageId = batchMessageId;
        this.totalRecords = totalRecords;
        this.settledCount = settledCount;
        this.settledVolume = settledVolume;
        this.rejectedCount = rejectedCount;
        this.rejectedVolume = rejectedVolume;
        this.rollbackExecuted = rollbackExecuted;
        this.auditLedgerBlockHeight = auditLedgerBlockHeight;
        this.processedAt = processedAt;
        this.statusSummary = statusSummary;
        this.processedReturns = processedReturns;
    }

    public String getBatchMessageId() { return batchMessageId; }
    public void setBatchMessageId(String batchMessageId) { this.batchMessageId = batchMessageId; }

    public int getTotalRecords() { return totalRecords; }
    public void setTotalRecords(int totalRecords) { this.totalRecords = totalRecords; }

    public int getSettledCount() { return settledCount; }
    public void setSettledCount(int settledCount) { this.settledCount = settledCount; }

    public BigDecimal getSettledVolume() { return settledVolume; }
    public void setSettledVolume(BigDecimal settledVolume) { this.settledVolume = settledVolume; }

    public int getRejectedCount() { return rejectedCount; }
    public void setRejectedCount(int rejectedCount) { this.rejectedCount = rejectedCount; }

    public BigDecimal getRejectedVolume() { return rejectedVolume; }
    public void setRejectedVolume(BigDecimal rejectedVolume) { this.rejectedVolume = rejectedVolume; }

    public boolean isRollbackExecuted() { return rollbackExecuted; }
    public void setRollbackExecuted(boolean rollbackExecuted) { this.rollbackExecuted = rollbackExecuted; }

    public long getAuditLedgerBlockHeight() { return auditLedgerBlockHeight; }
    public void setAuditLedgerBlockHeight(long auditLedgerBlockHeight) { this.auditLedgerBlockHeight = auditLedgerBlockHeight; }

    public Instant getProcessedAt() { return processedAt; }
    public void setProcessedAt(Instant processedAt) { this.processedAt = processedAt; }

    public String getStatusSummary() { return statusSummary; }
    public void setStatusSummary(String statusSummary) { this.statusSummary = statusSummary; }

    public List<BankSettlementReturnDto> getProcessedReturns() { return processedReturns; }
    public void setProcessedReturns(List<BankSettlementReturnDto> processedReturns) { this.processedReturns = processedReturns; }
}
