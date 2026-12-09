package com.subsidy.platform.disbursement.entity;

public enum ReleaseCondition {
    ON_APPROVAL,          // paid as soon as Finance approves
    ON_PROOF_VERIFIED,    // paid after proof of work is verified
    ON_UTILIZATION_CERT   // paid after the utilization certificate is accepted
}