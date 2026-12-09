package com.subsidy.platform.compliance.entity;

public enum SubmissionStatus {
    SUBMITTED,  // waiting for the officer
    VERIFIED,   // officer accepted the proof
    REJECTED    // officer did not accept it; beneficiary can submit again
}