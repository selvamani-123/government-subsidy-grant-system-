package com.subsidy.platform.treasury.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class TreasuryBatchXmlDto {
    private String messageId;
    private String schemeCode;
    private String districtName;
    private int numberOfTransactions;
    private BigDecimal controlSum;
    private String xmlPayload;
    private String initiatingParty;
    private String debtorAccount;
    private String debtorAgentIfsc;
    private Instant generatedAt;
    private List<String> applicationRefs;

    public TreasuryBatchXmlDto() {}

    public TreasuryBatchXmlDto(String messageId, String schemeCode, String districtName,
                               int numberOfTransactions, BigDecimal controlSum, String xmlPayload,
                               String initiatingParty, String debtorAccount, String debtorAgentIfsc,
                               Instant generatedAt, List<String> applicationRefs) {
        this.messageId = messageId;
        this.schemeCode = schemeCode;
        this.districtName = districtName;
        this.numberOfTransactions = numberOfTransactions;
        this.controlSum = controlSum;
        this.xmlPayload = xmlPayload;
        this.initiatingParty = initiatingParty;
        this.debtorAccount = debtorAccount;
        this.debtorAgentIfsc = debtorAgentIfsc;
        this.generatedAt = generatedAt;
        this.applicationRefs = applicationRefs;
    }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getSchemeCode() { return schemeCode; }
    public void setSchemeCode(String schemeCode) { this.schemeCode = schemeCode; }

    public String getDistrictName() { return districtName; }
    public void setDistrictName(String districtName) { this.districtName = districtName; }

    public int getNumberOfTransactions() { return numberOfTransactions; }
    public void setNumberOfTransactions(int numberOfTransactions) { this.numberOfTransactions = numberOfTransactions; }

    public BigDecimal getControlSum() { return controlSum; }
    public void setControlSum(BigDecimal controlSum) { this.controlSum = controlSum; }

    public String getXmlPayload() { return xmlPayload; }
    public void setXmlPayload(String xmlPayload) { this.xmlPayload = xmlPayload; }

    public String getInitiatingParty() { return initiatingParty; }
    public void setInitiatingParty(String initiatingParty) { this.initiatingParty = initiatingParty; }

    public String getDebtorAccount() { return debtorAccount; }
    public void setDebtorAccount(String debtorAccount) { this.debtorAccount = debtorAccount; }

    public String getDebtorAgentIfsc() { return debtorAgentIfsc; }
    public void setDebtorAgentIfsc(String debtorAgentIfsc) { this.debtorAgentIfsc = debtorAgentIfsc; }

    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }

    public List<String> getApplicationRefs() { return applicationRefs; }
    public void setApplicationRefs(List<String> applicationRefs) { this.applicationRefs = applicationRefs; }
}
