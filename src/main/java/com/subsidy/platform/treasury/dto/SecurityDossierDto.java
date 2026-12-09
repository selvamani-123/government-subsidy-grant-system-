package com.subsidy.platform.treasury.dto;

import java.time.Instant;

/**
 * Statutory CERT-In and NIST SP 800-162 Audit Dossier DTO.
 */
public class SecurityDossierDto {
    private String certificateId;
    private int totalControlsVerified;
    private int controlsPassed;
    private String certificationStatus;
    private String signoffOfficer;
    private String hmacAuditRootHash;
    private Instant timestamp;

    public SecurityDossierDto() {}

    public SecurityDossierDto(String certificateId, int totalControlsVerified, int controlsPassed,
                              String certificationStatus, String signoffOfficer,
                              String hmacAuditRootHash, Instant timestamp) {
        this.certificateId = certificateId;
        this.totalControlsVerified = totalControlsVerified;
        this.controlsPassed = controlsPassed;
        this.certificationStatus = certificationStatus;
        this.signoffOfficer = signoffOfficer;
        this.hmacAuditRootHash = hmacAuditRootHash;
        this.timestamp = timestamp;
    }

    public String getCertificateId() { return certificateId; }
    public void setCertificateId(String certificateId) { this.certificateId = certificateId; }

    public int getTotalControlsVerified() { return totalControlsVerified; }
    public void setTotalControlsVerified(int totalControlsVerified) { this.totalControlsVerified = totalControlsVerified; }

    public int getControlsPassed() { return controlsPassed; }
    public void setControlsPassed(int controlsPassed) { this.controlsPassed = controlsPassed; }

    public String getCertificationStatus() { return certificationStatus; }
    public void setCertificationStatus(String certificationStatus) { this.certificationStatus = certificationStatus; }

    public String getSignoffOfficer() { return signoffOfficer; }
    public void setSignoffOfficer(String signoffOfficer) { this.signoffOfficer = signoffOfficer; }

    public String getHmacAuditRootHash() { return hmacAuditRootHash; }
    public void setHmacAuditRootHash(String hmacAuditRootHash) { this.hmacAuditRootHash = hmacAuditRootHash; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
