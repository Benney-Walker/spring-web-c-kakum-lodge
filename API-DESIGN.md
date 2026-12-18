# Kakum Lodge: API Design Note

The design check-in for the book-a-cabin feature.

## 1. Resource model

| Resource | What it is | Stored in |
| --- | --- | --- |
| Cabin | Something a guest can stay in, with a nightly rate | `cabins` |
| Booking | One stay: cabin, check-in, check-out, guests, guest details, total price | `bookings` |
| Booking history entry | An append-only snapshot of a booking, taken on every write | `booking_history` |
| Idempotency key | Which booking a client's `Idempotency-Key` created | `idempotency_keys` |
| Availability | A read-only view: is a cabin free for some dates, and what would it cost | computed |

A stay covers the nights from check-in up to, **not including**, check-out. Two stays
overlap when `existing.checkIn < new.checkOut` and `new.checkIn < existing.checkOut`. So one
guest may leave on the day the next guest arrives.

## 2. What does not change

All of `/api/cabins` and `/api/bookings` (v1) keep the same paths, bodies and status codes,
including their error responses. The new feature lives under `/api/v2`. Only bookings get a
v2, because only bookings change.

## 3. Endpoints

| Method | URI | Purpose | Success |
| --- | --- | --- | --- |
| POST | `/api/v2/bookings` | Book a cabin. `Idempotency-Key` header required | `201` new, `200` repeat |
| GET | `/api/v2/bookings/{id}` | One booking, with its price | `200` |
| GET | `/api/v2/bookings/{id}/history` | Every change to a booking, oldest first | `200` |
| GET | `/api/v2/cabins/{cabinId}/availability?checkIn=&checkOut=` | Free or not, and a price quote | `200` |

Request body for POST (same fields as v1, stricter validation):

```json
{"cabinId": 3, "checkIn": "2027-01-08", "checkOut": "2027-01-11", "guests": 4,
 "guestName": "Nana Asante", "phone": "0277001122"}
```

Response (201, 200 and GET):

```json
{"id": 3, "cabinId": 3, "checkIn": "2027-01-08", "checkOut": "2027-01-11", "nights": 3,
 "guests": 4, "guestName": "Nana Asante", "phone": "0277001122",
 "totalPrice": 3600.00, "currency": "GHS"}
```

## 4. Status codes for POST /api/v2/bookings

| Code | When |
| --- | --- |
| `201 Created` | A new booking. `Location: /api/v2/bookings/{id}` |
| `200 OK` | A repeat (same key, same details). The original booking, same `Location`. Nothing created |
| `400 Bad Request` | A field is invalid, check-out is not after check-in, the JSON cannot be read, or the `Idempotency-Key` is missing, blank or longer than 64 characters. `fields` names each bad field |
| `404 Not Found` | The cabin does not exist |
| `409 Conflict` | The cabin is already booked for overlapping dates. The message gives the clashing dates |
| `422 Unprocessable Content` | The `Idempotency-Key` was already used with different booking details |

The other v2 endpoints: `404` for an unknown cabin or booking, and `400` for a bad id or bad
dates. History returns `404` only for a booking that never existed. A cancelled booking still
shows its history.

Every error has the body the API already used, so clients handle one shape:

```json
{"timestamp": "...", "status": 409, "error": "Conflict",
 "message": "Cabin 2 is already booked from 2026-12-20 to 2026-12-23", "fields": {}}
```

## 5. Exactly what happens when the same request is sent twice

The client creates one key (a UUID) for each booking it means to make, and sends the same
key on every retry of that booking.

| Situation | Result |
| --- | --- |
| Same key, same details, first request finished | `200` and the booking exactly as first created. Nothing new is stored |
| Same key, same details, first request still running | The second waits for the first, then gets the `200` above |
| Same key, different details | `422`. Nothing is created |
| Same key, but the first attempt failed (`400`, `404`, `409`) | Treated as a new request. A failure stores nothing, so a fixed retry can succeed |
| A new key with the same details (the app lost its key) | `409`, because it overlaps the first booking. Still no duplicate |

**How it is kept safe (decided before building):**
1. **The key** says "this is the same request". It is stored in the same transaction as the
   booking, so a booking never exists without its key, and a key never exists without its
   booking.
2. **A row lock on the cabin** (`SELECT ... FOR UPDATE`) makes all bookings for one cabin
   take turns. The key check and the overlap check run inside the lock, so two requests that
   arrive together cannot both pass. This works in the database, so it still holds with
   several copies of the app running.
3. **The overlap rule** is the safety net. If the key is lost, the dates still cannot be
   booked twice.

## 6. History

- One row per write, never updated or deleted: `CREATED`, `UPDATED`, `CANCELLED`.
- v2 creates are recorded, and so are v1 create, update and delete. This happens in the
  service, so v1 responses do not change.
- Each row is a full copy of the booking (dates, guests, guest details, price) plus the
  action, a sequence number and the time.

## 7. Seasonal pricing

The price is worked out by `StayPriceCalculator`, which asks a `NightlyRatePolicy` for the
rate of each night and adds them up. Today the policy is flat. Seasonal pricing is one new
`NightlyRatePolicy`. The price is stored with the booking and its history, so a later rate
change never alters an agreed stay.