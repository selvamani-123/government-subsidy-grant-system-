package com.subsidy.platform.treasury.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * DTO representing an electronic banking settlement return (ACK / NACK)
 * processed via RBI / PFMS 2.0 / NPCI APBS Clearing Interchange.
 * Lead Author: Yash Shrimali (Group 2 Lead System Architect & Sole Developer)
 */
public class BankSettlementReturnDto {
    private String batchMessageId;
    private String instructionId;
    private String endToEndId;
    private String applicationRef;
    private String beneficiaryName;
    private String accountNumberMasked;
    private String statusCode; // ACTC (Settled), ERR_NPCI_DE_SEEDED, ERR_RBI_KYC_DORMANT, ERR_LIMIT_EXCEEDED
    private BigDecimal settlementAmount;
    private String reasonDescription;
    private String utrNumber;
    private Instant settledTimestamp;

    public BankSettlementReturnDto() {}

    public BankSettlementReturnDto(String batchMessageId, String instructionId, String endToEndId,
                                   String applicationRef, String beneficiaryName, String accountNumberMasked,
                                   String statusCode, BigDecimal settlementAmount, String reasonDescription,
                                   String utrNumber, Instant settledTimestamp) {
        this.batchMessageId = batchMessageId;
        this.instructionId = instructionId;
        this.endToEndId = endToEndId;
        this.applicationRef = applicationRef;
        this.beneficiaryName = beneficiaryName;
        this.accountNumberMasked = accountNumberMasked;
        this.statusCode = statusCode;
        this.settlementAmount = settlementAmount;
        this.reasonDescription = reasonDescription;
        this.utrNumber = utrNumber;
        this.settledTimestamp = settledTimestamp;
    }

    public String getBatchMessageId() { return batchMessageId; }
    public void setBatchMessageId(String batchMessageId) { this.batchMessageId = batchMessageId; }

    public String getInstructionId() { return instructionId; }
    public void setInstructionId(String instructionId) { this.instructionId = instructionId; }

    public String getEndToEndId() { return endToEndId; }
    public void setEndToEndId(String endToEndId) { this.endToEndId = endToEndId; }

    public String getApplicationRef() { return applicationRef; }
    public void setApplicationRef(String applicationRef) { this.applicationRef = applicationRef; }

    public String getBeneficiaryName() { return beneficiaryName; }
    public void setBeneficiaryName(String beneficiaryName) { this.beneficiaryName = beneficiaryName; }

    public String getAccountNumberMasked() { return accountNumberMasked; }
    public void setAccountNumberMasked(String accountNumberMasked) { this.accountNumberMasked = accountNumberMasked; }

    public String getStatusCode() { return statusCode; }
    public void setStatusCode(String statusCode) { this.statusCode = statusCode; }

    public BigDecimal getSettlementAmount() { return settlementAmount; }
    public void setSettlementAmount(BigDecimal settlementAmount) { this.settlementAmount = settlementAmount; }

    public String getReasonDescription() { return reasonDescription; }
    public void setReasonDescription(String reasonDescription) { this.reasonDescription = reasonDescription; }

    public String getUtrNumber() { return utrNumber; }
    public void setUtrNumber(String utrNumber) { this.utrNumber = utrNumber; }

    public Instant getSettledTimestamp() { return settledTimestamp; }
    public void setSettledTimestamp(Instant settledTimestamp) { this.settledTimestamp = settledTimestamp; }
}
