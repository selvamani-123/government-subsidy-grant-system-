# Group 2 Technical Alignment & Unification Strategy
## 12-Slide Meeting Outline & Senior Engineering Speaking Script
**Infosys Springboard Virtual Internship — Group 2 Enterprise Capstone**  
**Presenter:** Yash Shrimali (Lead System Architect & Full-Stack Developer)  
**Teammate:** Prerna (Verification & Compliance Subsystem Lead)  
**Date:** November 16, 2026 | **Interactive Deck:** [Team_Discussion_and_Integration_Strategy_Deck.html](file:///C:/Users/YASH/OneDrive/Desktop/GSDTS-DELIVERABLES/Team_Discussion_and_Integration_Strategy_Deck.html)

---

## Slide 1: Welcome & Executive Alignment
### Topic: Synergizing System Architecture, Sovereign Treasury & Staged Compliance
* **Key Message:** A collaborative peer strategy to combine our individual workstreams into a single, cohesive, production-grade capstone for Group 2.
* **Speaking Script:**
  > *"Hi Prerna, thanks for taking the time for this technical sync. I went through your repository in detail, and I'm really excited about how well our two workstreams fit together. Today, I want to walk through what we both built, clear up any earlier confusion, and share a winning strategy for presenting one unified, high-scoring project to Evans."*

---

## Slide 2: Technical Audit Feedback & Genuine Recognition
### Topic: Commendable Engineering in Prerna's Codebase
* **Key Observations:**
  1. **Flyway Migration Discipline:** 12 sequential migrations (`V1` to `V12`) creating 21 clean relational tables with mathematical constraints (`allocated >= reserved + committed + disbursed`).
  2. **Concurrency Awareness:** Using `SELECT ... FOR UPDATE` in `BudgetService` shows great foresight in preventing double-allocation race conditions.
  3. **Security & Guardrails:** Binary magic-byte inspection (`%PDF`, PNG, JPEG) in `DocumentService`, along with the PostgreSQL append-only trigger on `workflow_history`.
* **Speaking Script:**
  > *"First, I want to sincerely commend your engineering. Your Flyway database migrations (`V1` to `V12`) are clean and well-structured, your use of `SELECT FOR UPDATE` shows strong awareness of concurrency risks, and your binary magic-byte validation is a great defensive security practice."*

---

## Slide 3: Context & Clearing Prior Misunderstandings
### Topic: Code Integrity Safeguards & The Holiday Communication Gap
* **The Reality:**
  - Earlier, there was ambiguity regarding whether Evans would mandate individual project submissions or a joint group submission.
  - We jointly emailed Evans seeking official clarification.
  - To protect **both of our academic and code integrity** in case individual grading was required, Yash cautiously recommended keeping our codebases distinct until Evans confirmed the final rule.
  - The long holiday hiatus paused informal discussions, leading to a misunderstanding that code was being withheld.
* **The Resolution:**
  - Yash has staged curated backend architecture onto a dedicated review branch (`feature/yash-sovereign-backend-v310`) in her repository, demonstrating total transparency and teamwork.
* **Speaking Script:**
  > *"I also want to clear the air about the code sharing topic from our last session. When we weren't sure whether Evans would grade us individually or as a team, we sent that email to ask him. While waiting for his answer, I suggested we work on our assigned responsibilities independently because I wanted to make sure neither of us got into any code integrity issues if he asked for 100% individual code. With the long holiday break in between, I understand how that might have felt like a lack of sharing. Now that we are aligning, I've prepared a dedicated review branch in your repo with my backend modules and test suite so you have full visibility into my code."*

---

## Slide 4: Architectural Synergy (Mapping the Two Workstreams)
### Topic: How Our Subsystems Naturally Complement Each Other
* **Prerna's Subsystems:**
  - Relational DDL (21 tables, append-only triggers).
  - Staged Tranche Subsystem (`compliance_submission` with milestone proof mandates).
  - Document Security (magic bytes & SHA-256 deduplication).
  - Citizen Privacy Masking (`Sunita J.`).
* **Yash's Master Enterprise Core:**
  - Two-Stage SpEL Scoring Engine (knockout gates + weighted priority).
  - Sovereign Treasury Engine (ISO 20022 `pain.001` XML batch generation + automated rollback).
  - DEC-004 Mobile Studio (50m Haversine radar + offline PWA + camera watermarks).
  - 26/26 Passing Automated Tests and 4 live Vercel portals.

---

## Slide 5: Why Direct Code Merge Fails (5 Critical Incompatibilities)
### Topic: Technical Trade-Offs & Why Cherry-Picking is Mandatory
1. **Divergence from Standardized Stack & Versions:** Group 2’s standard technology stack, toolchain, and approved versions were established and shared early on (**Spring Boot 3.2.x Enterprise LTS**, Java 17/21, Maven 3.9+). Prerna's individual implementation diverged into **Spring Boot 4.1.2** (an experimental, unreleased milestone on Spring Framework 7.0.x), creating severe servlet API, Jakarta EE, and dependency injection collisions with the team's standard stack.
2. **Database Engine & Datasource Config Deficit:** Prerna's configuration lacks database URL/driver (Hikari failure on startup). Yash's platform features dual H2 in-memory test + PostgreSQL production profiles.
3. **Automated Testing Deficit:** Prerna has 0% functional test coverage (1 empty test). Yash's platform has **26/26 passing automated tests**. A direct merge would invalidate the quality gate.
4. **Frontend Architecture Incompatibility:** Prerna's 1,900-line monolithic SPA (`app.js`) tightly coupled in `resources/static` vs Yash's **4 specialized sovereign portals** live on Vercel.
5. **Treasury & Governance Incompatibility:** Mock payment UUIDs (`TRSY-2026-uuid`) vs real ISO 20022 `pain.001.001.09` XML batches with automated zero-overdraft reverse reconciliation.
* **The Strategic Verdict:** A blind git merge would cause build failures and broken tests. **Cherry-picking** Prerna's high-value domain models into Yash's master platform is the only zero-regression solution.

---

## Slide 6: The Cherry-Pick Decision (Best of Both Worlds)
### Topic: What Group 2 Adopts from Prerna's Codebase
1. **Flyway Migration Scripts (`V1` to `V12`):** Pure SQL versioned migrations.
2. **Binary Magic-Byte Inspection (`DocumentService`):** Strict file upload validation.
3. **Citizen Privacy Masking (`TrackingService`):** Name masking algorithm (`Sunita J.`).
4. **Staged Compliance Proofs (`compliance_submission`):** Multi-installment milestone tracking.

---

## Slide 7: Yash's Master Enterprise Core Capabilities
### Topic: Milestone v3.1.0 Sovereign Architecture
* ISO 20022 `pain.001.001.09` Sovereign Banking Batches.
* Automated Zero-Overdraft Reverse Settlement Rollback.
* Two-Stage SpEL Scoring Engine with Quota Multiplying.
* DEC-004 Mobile Field Inspection Studio (50m GPS Radar + Camera Watermarking).
* 36-District GIS State Telemetry & RTI Section 4(1)(b) Register.
* Section 65B Indian Evidence Act Cryptographic Dossier.
* 26/26 Passing Integration & Unit Tests (`BUILD SUCCESS`).

---

## Slide 8: Why One Unified Deliverable for Evans Wins
### Topic: Group 2 Presentation Strategy
* **The Strategic Choice:** Presenting two separate or competing projects creates confusion for the mentor, invites unnecessary comparisons, and dilutes our score.
* **The Winning Advantage:** Presenting **one cohesive, production-grade enterprise platform** demonstrates:
  1. High engineering maturity and professional peer collaboration.
  2. Zero duplicate work.
  3. Superior grading from Evans and the evaluation committee.

---

## Slide 9: Academic Balance: Exams & Teammate Status
### Topic: Balancing Prerna's Exams and Addressing Team Contribution for Evans
* **Prerna's Upcoming University Exams:** Prerna has upcoming university semester exams. The cherry-pick strategy ensures her engineering work (Flyway migrations, document security, staged tranches) is **100% credited and showcased** to Evans without overburdening her with heavy coding during exams.
* **Other Teammates Status:** Neither Gayatri, Harshini, nor Selvamani have reached out or contributed code during this milestone sprint. If Evans inquires about overall team engagement, Yash and Prerna present an objective, united front: Yash and Prerna drove the project deliverables to completion.
* **Sustainable Division:** Yash carries the master enterprise core, ISO 20022 banking, mobile PWA, 26 tests, and Vercel cloud hosting, while integrating Prerna's domain contributions into a unified final repository.

---

## Slide 10: Curated Backend Code Staging Inventory
### Topic: Exact Breakdown of the 11 Staged Files
* Staged on branch `feature/yash-sovereign-backend-v310` in `https://github.com/prerna2413/government-subsidy-grant-system`:
  1. `TreasuryBatchService.java` & `TreasuryBatchController.java` (ISO 20022 clearing & settlement rollback engine).
  2. `TreasuryBatchXmlDto.java`, `BankSettlementReturnDto.java`, `BankSettlementResultDto.java`.
  3. `DistrictGisService.java`, `DistrictGisController.java`, and `DistrictGisTelemetryDto.java` (36-district state telemetry).
  4. `TreasuryAndGisIntegrationTest.java` (Integration tests demonstrating concurrency locking and XML generation).
  5. `SOVEREIGN_TREASURY_AND_GIS_BRIEFING.md` & `TEAM_COLLABORATION_AND_UNIFICATION_STRATEGY.md`.

---

## Slide 11: Evans Meeting Script (Single Unified Pitch)
### Topic: Today's Mentor Presentation Script
* **The Script:**
  > *"Evans, Prerna and I conducted a collaborative peer review of each other’s code repositories. We agreed on an optimal engineering decision: to adopt the cherry-pick strategy. We are taking Prerna's clean Flyway migration scripts, document magic-byte validation, and staged compliance proof tranches, and integrating them into our master enterprise platform—which features our Two-Stage SpEL scoring engine, ISO 20022 sovereign banking batches, DEC-004 mobile radar studio, and 26 passing automated tests. We are presenting this as one cohesive, production-grade platform for Group 2."*

---

## Slide 12: Conclusion & Unified Capstone Roadmap
### Topic: Immediate Actions & The New Unified Master Repository
* Conduct the alignment meeting with Prerna.
* Push `feature/yash-sovereign-backend-v310` to her repository for GitHub visibility.
* Deliver the unified presentation to Evans.
* Shift to the new unified Group 2 repository for final milestone sign-off.
