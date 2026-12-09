# AnudanSetu – Test Execution & Validation Report

## 1. Test Suite Summary

- **Platform Version**: AnudanSetu v0.0.1-SNAPSHOT (Spring Boot 4.1.2, Java 17)
- **Profile**: `test` (`spring.profiles.active=test`)
- **Database Engine**: H2 in-memory in PostgreSQL compatibility mode (`jdbc:h2:mem:testdb;MODE=PostgreSQL`)
- **Test Provider**: Apache Maven Surefire Plugin 3.5.6 with JUnit Platform 5.10.x
- **Total Tests Executed**: 20
- **Passed**: 20 (100%)
- **Failed**: 0 (0%)
- **Errors**: 0 (0%)
- **Skipped**: 0 (0%)

---

## 2. Test Breakdown by Class

### 2.1 `BeneficiaryIsolationTest` (6 Tests — ALL PASSED)
Verifies server-side authorization and IDOR protection under P0.1.
- `testBeneficiaryAccessOwnProfile`: Beneficiary accessing own profile returns 200 OK with correct PII.
- `testBeneficiaryCannotAccessOtherProfile`: Cross-beneficiary access blocked with 403 FORBIDDEN.
- `testGetMyProfile`: Calling `GET /api/beneficiaries/me` resolves caller's record cleanly.
- `testBeneficiaryCannotAccessOtherApplication`: Application cross-inspection blocked with 403 FORBIDDEN.
- `testBeneficiaryApplicationListFiltered`: `GET /api/applications` filters out all third-party applications.
- `testBeneficiaryCannotAccessOtherDocuments`: Application document listings blocked for cross-beneficiary queries with 403 FORBIDDEN.

### 2.2 `LoginRateLimitingTest` (5 Tests — ALL PASSED)
Verifies brute-force protection and account lockout under P0.2.
- `testUnderThresholdDoesNotLock`: 4 failed attempts allow subsequent attempt.
- `testFifthFailedAttemptLocksAccount`: 5th failure triggers account lockout with 429 TOO_MANY_REQUESTS.
- `testSuccessfulLoginClearsFailedAttempts`: Successful authentication resets failure counter.
- `testUsernameNormalization`: Throttling operates case-insensitively across uppercase/lowercase inputs.
- `testIpRateLimitingAcrossAccounts`: Aggregate brute-force attacks across accounts trigger IP lockout with 429 TOO_MANY_REQUESTS.

### 2.3 `FinancialSafetyAndTreasuryTest` (4 Tests — ALL PASSED)
Verifies financial isolation and simulation transparency under P0.3.
- `testSimulatedDisbursementFlag`: Mock disbursement marks installment with `isSimulated=true` and `TRSY-` reference.
- `testRealTreasuryOfflineRejection`: Disabling simulation in production mode rejects transactions with 503 SERVICE_UNAVAILABLE.
- `testIso20022BatchGeneration`: Generates compliant pain.001.001.09 payment message batch.
- `testBankSettlementReturnRollback`: NACK returns atomically revert disbursed balances back to committed funds.

### 2.4 `TreasuryAndGisIntegrationTest` (4 Tests — ALL PASSED)
Verifies GIS telemetry across all 36 Maharashtra districts and ISO 20022 clearing integrations.
- `testGenerateIso20022XmlBatch`: Validates ISO 20022 structure and control sums.
- `testProcessSettlementReturnWithRollback`: Verifies settlement return ingestion and ledger block height increment.
- `test36DistrictsGisTelemetry`: Verifies GIS telemetry data for all 36 administrative districts in Maharashtra.
- `testSecurityAuditDossierEndpoint`: Verifies statutory CERT-In / NIST SP 800-162 compliance clearance (14/14 controls).

### 2.5 `PlatformApplicationTests` (1 Test — PASSED)
- `contextLoads`: Verifies Spring Boot application context bootstraps cleanly.

---

## 3. Build & Packaging Validation
- Command: `.\mvnw.cmd package -DskipTests=true`
- Output: `platform-0.0.1-SNAPSHOT.jar` assembled with nested dependencies in `BOOT-INF/lib/` and verified executable main class `com.subsidy.platform.PlatformApplication`.
