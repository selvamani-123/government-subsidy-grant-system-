package com.subsidy.platform.disbursement.entity;

public enum InstallmentStatus {
    PLANNED,    // waiting for its condition (proof / certificate)
    READY,      // allowed to be paid now
    PAID,       // money sent
    SUSPENDED,  // blocked because of a compliance problem
    CANCELLED   // will never be paid
}