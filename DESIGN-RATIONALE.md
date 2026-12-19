# Design Rationale

## Why an Idempotency-Key header for retry safety

A guest's app on a weak connection cannot tell "my request was lost" apart from "my request
worked but the answer was lost". It can only send again. The server must be able to say:
"I have already done this one."

| Option | Why not chosen |
| --- | --- |
| Rely on the overlap check alone | A retry would get `409` for its own booking. The guest is told "already booked" when the booking is theirs. The app cannot tell success from refusal |
| Match on the booking details (same cabin, dates and name) | Two genuine bookings can look the same. The server would be guessing |
| Make the client `PUT` to an id it chose | Changes the URI design and makes the client pick database ids |
| **`Idempotency-Key` header** | The client says exactly which attempts are "the same request". This is a widely used pattern for payment and booking APIs |

The key alone is not enough when requests arrive **at the same time**. So the key check runs
inside a **database row lock on the cabin**. Every booking for one cabin takes its turn. The
second copy of a request finds the first one's key and replays it. I chose a database lock
over a Java lock because the lock lives in PostgreSQL. It still works with two copies of the
app running.

The overlap rule stays as a second layer. If an app loses its key and sends a new one, the
dates are already taken, so the answer is `409`. Even then there is no duplicate.

## Why these status codes

- **`201` + `Location`** for a new booking: the standard REST answer to a create, and the
  client learns where the booking lives.
- **`200`** for a replay: nothing was created this time, so `201` would not be true. The body
  and `Location` are the same as the first answer, so a client that only reads the body
  works either way.
- **`409 Conflict`** for overlapping dates: the request is valid, but it clashes with the
  current state of the cabin. The message gives the clashing dates, but no guest details.
- **`422`** for a key reused with other details: the request itself is well formed (not
  `400`), and it is not a clash with a booking (not `409`). It is a client mistake with the
  key, and the client must not simply retry it.
- **`400` with `fields`** for bad input, so a form can show the error next to the right box.
- **`404`** when the cabin or booking does not exist.

Failed attempts are not remembered. A `404` or `409` creates nothing, so letting the same key
try again is safe. It also means a guest is not stuck with an old refusal.

## Why v2, and how v1 stays exactly as it was

The front desk relies on v1. Adding an overlap check to `POST /api/bookings` would change
what it returns, so v1 is not touched. The new behaviour gets a new path, `/api/v2/bookings`.

- v1 controllers, DTOs and responses are unchanged, and the original tests pass as they are.
- The v2-only error handler (`BookingApiV2ExceptionHandler`) is limited to the v2
  controllers. So even v1's edge-case errors, such as unreadable JSON, still get Spring's
  default response.
- v1 writes now also record history and store a price, inside the service. That adds data
  but changes no v1 response.

**Trade-off:** v1 can still double-book, because it was left alone on purpose. v2 refuses to
overlap any booking, v1 ones included. Moving the front desk to v2 closes the gap.

## How seasonal pricing fits without a rewrite

The business said the nightly rate will soon depend on the dates. Three choices make that a
small change:

1. **Price per night.** `StayPriceCalculator` asks a `NightlyRatePolicy` for the rate of each
   night and adds them up. A stay across two seasons is priced correctly with no extra code.
2. **One place to change.** `NightlyRatePolicy` is an interface. Today's `FlatNightlyRatePolicy`
   returns the cabin's rate. Seasonal pricing is one new class. The booking service,
   controllers, DTOs, URIs and database do not change.
3. **The price is stored when the booking is made**, with the booking and in its history. A
   new season never changes the price of a stay that was already agreed.

The response has carried `totalPrice` and `currency` from day one, so clients will not need
a new field.

**Proof:** `SeasonalPricingTest` runs the whole application with a test-only
`DecemberPeakRatePolicy` swapped in, and nothing else changed. A stay from 30 December to
2 January is priced at 2 × 2400 + 1200 = 6000.00. The availability quote uses the same rates.

## How history is never lost

- Every write adds a row to `booking_history`: v2 create, and v1 create, update and delete.
  Nothing updates or deletes those rows.
- Each row is a full copy of the booking, so a disputed stay can be rebuilt from history
  alone, even after the booking was cancelled.
- The booking and its history row are saved in one transaction: both are saved, or neither.

## Where the logic lives

Controllers only read the request and choose `201` or `200`. The service layer holds every
rule: the overlap check, the key check and replay, pricing and history. Repositories are
Spring Data interfaces with derived queries. The overlap query is
`findByCabinIdAndCheckInBeforeAndCheckOutAfterOrderByCheckInAsc`. All dependencies use
constructor injection. Entities never leave the service layer: every response is a record DTO.
