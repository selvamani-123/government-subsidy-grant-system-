# AnudanSetu – Security Architecture & Implementation Report

## Overview
This document details the security posture improvements implemented across the AnudanSetu subsidy platform. It focuses on P0.1 Beneficiary-Level Data Isolation, P0.2 Authentication Rate Limiting, and P0.3 Financial Simulation Safety.

---

## 1. P0.1 Beneficiary-Level Data Isolation (IDOR Defense)

### 1.1 Threat Model & Attack Vector
In municipal and state DBT (Direct Benefit Transfer) architectures, citizen personally identifiable information (PII) including Aadhaar hash, bank coordinates, land parcel records, and annual income certificates are managed by the application intake module. An IDOR vulnerability allows attacker account `A` to substitute entity IDs (`/api/beneficiaries/{id}`) to exfiltrate records of citizen `B`.

### 1.2 Access Control Architecture
- **Subject Representation**: `CurrentUser` extracts the authenticated subject from the JWT SecurityContext:
  ```java
  public Long beneficiaryId() {
      return longClaim("beneficiaryId");
  }
  ```
- **Access Decision Evaluation**:
  ```java
  public void checkBeneficiary(Long targetBeneficiaryId) {
      if (jwt() == null) return;
      if (hasRole("BENEFICIARY")) {
          Long myBeneficiaryId = beneficiaryId();
          if (myBeneficiaryId == null || !myBeneficiaryId.equals(targetBeneficiaryId)) {
              throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                      "Access denied: unauthorized beneficiary access");
          }
      }
  }
  ```
- **Enforcement Points**:
  - `GET /api/beneficiaries/{id}`: Blocks access if `target != callerBeneficiaryId`.
  - `GET /api/beneficiaries`: Filters result set to only the caller's profile.
  - `GET /api/beneficiaries/me`: Explicit self-service endpoint resolving caller's linked profile.
  - `GET /api/applications/{id}`: Inspects `app.getBeneficiaryId()`.
  - `GET /api/applications`: Scopes list to applications created by caller.
  - `POST /api/applications/{id}/documents`: Prohibits document uploads to unauthorized applications.
  - `GET /api/applications/{id}/documents` & `GET /api/documents/{docId}/download`: Prohibits inspecting or downloading files attached to other citizens' dossiers.

---

## 2. P0.2 Login Rate Limiting & Brute-Force Protection

### 2.1 Defense-in-Depth Strategy
To defend against automated credential stuffing and brute-force dictionary attacks against government portal credentials, a dual-tier rate limiting engine is integrated directly into `AuthService`:

1. **Target Account Layer**:
   - Keys: Normalized username (`username.trim().toLowerCase()`).
   - Threshold: Maximum 5 consecutive failed attempts within a 15-minute sliding window.
   - Penalty: Account-level lock for 15 minutes (`429 TOO_MANY_REQUESTS`).
2. **Origin IP Layer**:
   - Keys: Client IP (resolved from `X-Forwarded-For` header or socket).
   - Threshold: Maximum 20 aggregated failed attempts across any usernames within 15 minutes.
   - Penalty: IP-level lockout for 15 minutes (`429 TOO_MANY_REQUESTS`).
3. **Timing-Safe User Enumeration Prevention**:
   - Generic response: `401 Unauthorized ("Invalid username or password")` for non-existent users, wrong passwords, and disabled accounts.
   - Lockout check occurs *before* database or BCrypt operations, mitigating CPU-exhaustion denial of service attacks.

---

## 3. P0.3 Mock Treasury Safety & Financial Isolation

### 3.1 Financial Safety Guardrails
1. **Explicit Simulation Mode**:
   - The platform strictly differentiates mock disbursements from real banking transactions using `is_simulated` (BOOLEAN).
   - Mock disbursements generate references matching `TRSY-YYYYMMDD-XXXX`.
2. **Fail-Closed Gateways**:
   - If `treasury.mode=REAL` and `treasury.simulation.enabled=false`, invoking disbursement release without a live external gateway is immediately rejected with `503 SERVICE_UNAVAILABLE`.
3. **Statutory Integrity & DLT Block Height Verification**:
   - All settlement responses update the local budget and ledger block heights (`>180L`).
   - NACK/Rejected transactions automatically trigger atomic balance rollbacks from disbursed to committed state, avoiding unbacked fund leakage.
