# Test Notes

Run with `mvn test`. Tests use an in-memory H2 database, so no PostgreSQL server is needed.
Each Spring test context gets its own fresh database.

## What is covered

| Test class | What it proves |
| --- | --- |
| `BookingApiTest`, `CabinApiTest` | The original v1 contract. **Unchanged**, still green |
| `CabinBookingApiTest` | v2 happy path (`201`, `Location`, price), and every error path: `400` field errors, check-out not after check-in, missing, blank and over-long key, unreadable JSON, bad id; `404` unknown cabin and booking; `409` overlap, including a v1 booking; `422` key reused with other details |
| `CabinBookingApiTest` (retry) | **A repeated request returns `200` with the same booking, and the cabin still has one booking.** A failed attempt can be retried with the same key. A lost key still gets `409`, not a duplicate. Back-to-back stays are allowed |
| `CabinBookingConcurrencyTest` | 8 threads send the **same request at the same moment**: exactly 1 booking. 8 threads with different keys for the same dates: 1 created, 7 refused with a conflict |
| `BookingHistoryApiTest` | Create (v2), update (v1) and cancel (v1) give 3 entries in order. History survives a cancel. v1 creates are recorded. Unknown booking is `404` |
| `CabinAvailabilityApiTest` | Free and booked answers, no guest details leaked, nothing created, `404` and the `400` cases |
| `OpenApiContractTest` | The published spec at `/v3/api-docs` lists every v2 status code, the required `Idempotency-Key` header, the `Location` header and the `ApiError` shape |
| `StayPriceCalculatorTest`, `SeasonalPricingTest` | Flat pricing; a stay across two seasons; the whole app with a seasonal policy swapped in, with no other change |

## Cost of the test setup

Most API test classes reload the Spring context after each test
(`@DirtiesContext(classMode = AFTER_EACH_TEST_METHOD)`). Each test then starts from the same
sample data, so ids are predictable (for example, a new booking is always `/bookings/3`).

- **Cost:** a context start per test, so the suite takes noticeably longer than a shared context.
- **Why not roll back with `@Transactional` instead:** a rollback undoes rows, not the database
  id counter, so the expected ids would drift between tests. The concurrency test also needs
  real commits from several threads, which a rolled-back test transaction cannot give.
- **Exceptions:** `OpenApiContractTest` reads only the generated spec and shares a context.
  `SeasonalPricingTest` has its own context through `@Import`.