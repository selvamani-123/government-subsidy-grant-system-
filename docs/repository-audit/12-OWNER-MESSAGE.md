# 12 · MESSAGE TO REPOSITORY OWNER
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

The following is a professional message you can send directly to the repository owner. It is concise, respectful, and asks only for what we genuinely cannot determine from the source code.

---

**Subject:** Technical Questions About AnudanSetu — Government Subsidy & Grant System

---

Hi Prerna,

I recently came across your AnudanSetu repository on GitHub and have been studying it closely. It's a well-designed Spring Boot application with a thoughtful workflow — the two-level approval process, budget ledger, and eligibility scoring engine are particularly impressive.

I'm setting it up locally for study/evaluation purposes and had a few quick questions:

---

**1. Java version**
The `pom.xml` specifies Java 17, but the footer mentions "Java 26, Spring Boot 4." Which JDK version did you develop and test with?

**2. BENEFICIARY user creation**
The `DemoUserSeeder` creates admin, field, district, and finance users, but not a user with the `BENEFICIARY` role. How is a beneficiary user expected to be created? Is there a registration flow, or should we insert one directly into the database?

**3. Eligibility rule expressions**
The scoring engine uses Spring Expression Language (SpEL) with variables: `annualIncome`, `landAreaAcres`, `category`, `firstTime`, and `amountRequested`. Could you share one or two example rule expressions (KNOCKOUT and WEIGHTED) that you used while developing the application?

**4. Compliance document references**
The compliance proof submission stores a `documentRef` as a plain text string. Was this intended to reference an uploaded `application_document` by its storage key, or is it meant to be an external reference (e.g., a government portal document number)?

**5. Database seed data**
Is there a SQL dump or seed file with pre-configured schemes, eligibility rules, and test applications? The auto-seeder only creates users and geography. Even a simple example scheme configuration would help us test the full workflow.

**6. Treasury integration**
The payment function generates a local mock reference (`TRSY-{date}-{uuid}`). Was there a plan to integrate a real treasury API, and if so, is there any specification for it?

---

I want to be clear that we have been able to run the application locally using the existing defaults — no credentials or secrets from you are needed. These questions are purely for clarification and to better understand your design intent.

Thank you for making this available on GitHub. It's a genuinely useful reference for government workflow systems.

Best regards

---

> [!NOTE]
> Do NOT ask the owner to send passwords, API keys, JWT secrets, or database credentials over email or chat. We have confirmed that the defaults in the repository are sufficient to run the application locally.
