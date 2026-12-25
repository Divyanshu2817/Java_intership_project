# Finance REST API Backend

Secure, tested REST API for a personal expense and budget tracker built for a **fictional Indore mutual fund distributor**.
Java 25 · Spring Boot 3 · PostgreSQL · Redis · JWT · OpenAPI · Docker Compose.

![Architecture](docs/architecture.png)

```mermaid
flowchart LR
  C[Web / Mobile clients] --> F[Filters: RequestId, RateLimit, JWT]
  F --> CT[Controllers + RBAC]
  CT --> S[Services]
  S --> R[Repositories JPA]
  R --> DB[(PostgreSQL)]
  S -. cache .-> RD[(Redis)]
  CT --> EH[GlobalExceptionHandler]
```

## Quick start
```bash
docker compose up --build          # API on http://localhost:8080
# Swagger UI:  http://localhost:8080/swagger-ui.html
# OpenAPI:     http://localhost:8080/v3/api-docs
```
Local without Docker: start Postgres (`financedb`, user/pass `finance`) then `mvn spring-boot:run`.

Demo accounts (seeded, **change/remove in production**): `admin/Admin@123`, `staff/Staff@123`, `user/User@123`.

## Domain & endpoints (20)
| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `PATCH /api/admin/users/{id}` |
| Customers | `POST/GET /api/customers`, `GET/PUT/DELETE /api/customers/{id}` (search, filter, pagination, sorting) |
| Loans | `POST/GET /api/loans`, `GET /api/loans/{id}`, `GET /api/loans/{id}/schedule`, `POST /api/loans/{id}/repayments`, `GET /api/customers/{id}/loans` |
| Stocks | `GET /api/stocks`, `GET /api/stocks/{id}`, `GET /api/stocks/{id}/prices?from&to&adjusted`, `GET /api/stocks/{id}/financials` |
| Portfolio | `POST /api/customers/{id}/holdings`, `GET /api/customers/{id}/portfolio` |

## Database design
`customers`, `app_users`, `loans` → `repayments` (1:N), `stocks` → `stock_prices`, `stock_splits`, `company_financials`, `holdings` (customer × stock, unique). Schema is versioned with Flyway (`src/main/resources/db/migration`). Money is `NUMERIC` (never float), unique constraints guard duplicates, indexes cover every filter/join used by the API.

## Handling the messy data
- **EMI dates shifted by holidays**: each instalment stores `scheduled_date` and `due_date`; `HolidayCalendar` skips Sundays, 2nd/4th Saturdays and national holidays.
- **Lakhs and rupees mixed**: `MoneyNormalizer` turns `5 lakh`, `7.5L`, `Rs 12,00,000`, `1.2 Cr` into rupees before storing; financials are returned in rupees and lakhs.
- **Stock splits not adjusted**: raw closes are stored untouched; `adjusted=true` divides pre-split prices by the cumulative split ratio.

## Security (OWASP API Top 10)
| Risk | Mitigation |
|---|---|
| Broken object-level authorisation | `@access.isOwner` – a USER only reads their own customer's loans/portfolio |
| Broken authentication | BCrypt, HS256 JWT with expiry, generic login errors, timing-equalised unknown-user path, strict login rate limit |
| Broken function-level authorisation | Role checks with `@PreAuthorize` (ADMIN / STAFF / USER); self-registration only creates USER |
| Excessive data exposure / mass assignment | DTOs only; PAN masked; no entity ever serialised |
| Unrestricted resource consumption | Per-IP rate limiting (429 + Retry-After), page size capped at 100, date range capped |
| Injection | JPA/Criteria parameter binding, whitelisted sort fields, bean validation |
| Security misconfiguration | Stateless, no stack traces in responses, security headers, secrets via env vars |
| Improper inventory / logging | OpenAPI spec, structured logs with request id, no bodies/passwords logged |

## Tests, coverage, load test
```bash
mvn verify                         # unit + integration tests (H2) + JaCoCo check (>= 75% line coverage)
open target/site/jacoco/index.html # coverage report; surefire results in target/surefire-reports
RATE_LIMIT_RPM=1000000 docker compose up --build -d
k6 run k6/load-test.js             # 200 req/s for 60 s, threshold p95 < 300 ms
./scripts/export-openapi.sh        # writes docs/openapi.json + openapi.yaml
```
Import `postman/finance-api.postman_collection.json` into Postman (run *Login* first; it stores the token).

## Configuration
`DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET (>=32 bytes), JWT_EXPIRY_MINUTES, RATE_LIMIT_RPM, AUTH_RATE_LIMIT_RPM, CACHE_TYPE (simple|redis), REDIS_HOST, SEED_ENABLED`.

## Known limitations
Rate limiting is in-memory per instance (use Redis for multi-instance); role changes apply after the user logs in again (role is in the JWT); sample market and financial data is illustrative, not real.
