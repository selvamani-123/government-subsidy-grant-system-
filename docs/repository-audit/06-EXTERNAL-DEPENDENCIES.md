# 06 · EXTERNAL DEPENDENCIES & CREDENTIALS
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

> [!CAUTION]
> Never share actual secrets over chat. The table below identifies what configuration is **needed** — not what values to use. Never commit real credentials to source control.

---

## 1. Configuration Variables Required

| Variable | Source | Purpose | Used In | Mandatory | Default | Owner Required? |
|---|---|---|---|---|---|---|
| `spring.datasource.url` | `application-local.properties` or env | PostgreSQL JDBC URL | Spring Boot autoconfigure | **YES** | None | **No** — you configure your own |
| `spring.datasource.username` | Same | DB username | Spring Boot | **YES** | None | **No** |
| `spring.datasource.password` | Same | DB password | Spring Boot | **YES** | None | **No** |
| `app.jwt.secret` | `application-local.properties` or env `APP_JWT_SECRET` | Signs/verifies all JWT tokens | `JwtConfig.java` | **YES (dev default exists)** | `dev-only-secret-change-me-in-production-0123456789` | **No** — generate your own |
| `app.demo.password` | `application-local.properties` or env | Password for demo users | `DemoUserSeeder.java` | No | `Demo@1234` | **No** |
| `app.integration.api-key` | `application-local.properties` or env | Protects M2M integration endpoints | `IntegrationController.java` | No | `dev-integration-key-change-me` | **No** — set your own |
| `app.upload-dir` | `application.properties` | Local filesystem path for uploaded files | `ApplicationDocumentController` | No | `uploads` | **No** |
| `spring.profiles.active` | `application.properties` | Activates local demo seeder | Spring Boot | No | `local` | **No** |
| `spring.servlet.multipart.max-file-size` | `application.properties` | Max upload size per file | Spring Boot | No | `5MB` | **No** |
| `spring.servlet.multipart.max-request-size` | `application.properties` | Max upload request size | Spring Boot | No | `6MB` | **No** |

---

## 2. External Services

| Service | Purpose | Mandatory? | Current Status | Notes |
|---|---|---|---|---|
| **PostgreSQL database** | Persistent data storage | **YES — Blocking** | Not provided in repo | You must install/provide PostgreSQL |
| **Google Fonts CDN** | Noto Sans / Noto Sans Devanagari fonts | No | Referenced in `index.html` | App degrades gracefully to system fonts without it |
| **Treasury API (external)** | Real payment disbursement | No | **MOCK only** — `TRSY-{date}-{uuid}` reference generated locally | The integration endpoint `/api/integration/treasury/payment-status` exists for the treasury to call back — but no outbound treasury call is made |

---

## 3. What Is Definitely NOT Required From the Repository Owner

| Item | Status |
|---|---|
| Email/SMTP credentials | Not needed — no email functionality |
| SMS provider credentials | Not needed — no SMS functionality |
| Cloud storage credentials (S3/GCS/Azure) | Not needed — files stored on local filesystem |
| OAuth2 / social login credentials | Not needed — custom JWT auth only |
| Payment gateway API key | Not needed — payments are mocked |
| Aadhaar API or government data API key | Not needed — no external ID verification |
| Maps API key | Not needed — GPS coordinates are stored as numbers |
| AI/ML API key | Not needed — no AI integration |
| Redis / cache credentials | Not needed — no caching layer |
| Message broker credentials | Not needed — no Kafka/RabbitMQ |

---

## 4. What You DO Need to Run the Application

You can run this application **completely independently** without contacting the repository owner, provided you:

1. **Install PostgreSQL** (version 13+ recommended)
2. **Create a database** (e.g., `anudansetu`)
3. **Create a database user** with full privileges on that database
4. **Create `src/main/resources/application-local.properties`** with:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/anudansetu
spring.datasource.username=your_db_user
spring.datasource.password=your_db_password
# Optional overrides:
# app.jwt.secret=your-at-least-32-char-secret-here
# app.demo.password=Demo@1234
# app.integration.api-key=your-integration-api-key
```

5. **Run the application** — Flyway will create all tables automatically.
6. **DemoUserSeeder** will create these accounts on first startup (profile=local):

| Username | Password | Role | District |
|---|---|---|---|
| `admin` | `Demo@1234` | ADMINISTRATOR | None (state-level) |
| `field1` | `Demo@1234` | FIELD_OFFICER | Pune (1) |
| `district1` | `Demo@1234` | DISTRICT_OFFICER | Pune (1) |
| `finance1` | `Demo@1234` | FINANCE_APPROVER | Pune (1) |
| `district2` | `Demo@1234` | DISTRICT_OFFICER | Mumbai (2) |

> There is no BENEFICIARY demo user seeded automatically.

---

## 5. Security Notes

- The JWT secret default (`dev-only-secret-change-me-in-production-0123456789`) is exactly 50 characters and satisfies the 32-character minimum check in `JwtConfig.java`. It is safe for local development but **must be changed before any public deployment**.
- The integration API key default (`dev-integration-key-change-me`) is committed in source code as the default. Change it before exposing the integration endpoints.
- No secrets are hardcoded as actual working values — all sensitive values use `@Value("${property:default}")` where the default is clearly marked as a development placeholder.
