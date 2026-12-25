# Test report

Generate the real numbers with `mvn verify`; paste the results below before submitting.

| Item | Where to find it | Result |
|---|---|---|
| Tests run / failed | `target/surefire-reports/*.txt` | _fill in_ |
| Line coverage (target >= 75%) | `target/site/jacoco/index.html` | _fill in_ |
| Load test p95 @ 200 req/s (target < 300 ms) | k6 summary output | _fill in_ |
| Endpoints returning raw 500 | none by design (GlobalExceptionHandler) | verify in k6 `http_req_failed` |

## Test inventory
Unit: EmiCalculator, HolidayCalendar, MoneyNormalizer, SplitAdjuster, RateLimitFilter, JwtService, PageUtil.
Integration (MockMvc + H2, Flyway schema): authentication and RBAC, registration validation, customer CRUD/search/pagination,
duplicate and delete-protection conflicts, loan creation/EMI/schedule/holiday shifting, payments (partial, full, over, future),
stock listing, raw vs adjusted prices, financial unit normalisation, portfolio weighted average, ownership checks,
error format (400/401/403/404/405/409), health and OpenAPI endpoints.
