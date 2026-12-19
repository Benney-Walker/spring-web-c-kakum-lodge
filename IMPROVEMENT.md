# One Improvement: Availability Check with a Price Quote

`GET /api/v2/cabins/{cabinId}/availability?checkIn=2027-01-08&checkOut=2027-01-11`

```json
{"cabinId": 3, "checkIn": "2027-01-08", "checkOut": "2027-01-11", "available": true,
 "nights": 3, "quotedPrice": 3600.00, "currency": "GHS", "bookedRanges": []}
```

When the cabin is taken, `available` is `false` and `bookedRanges` lists the clashing dates,
for example `{"checkIn": "2026-12-20", "checkOut": "2026-12-23"}`. Guest names and phone
numbers are never shown.

## Why it matters

**For the guest and the app.** Today the only way to find out whether dates are free is to
try to book and get a `409`. With this endpoint, the app can show free dates and the full
price before the guest commits. It can also suggest moving the stay, because it knows which
dates clash. Fewer failed bookings means fewer guests who give up.

**For the front desk.** When a guest phones and asks "is Riverside free next weekend, and
how much?", staff get the answer and the exact price in one call. They do not have to read
the booking list and work out the dates and the sum by hand.

**For the lodge, with seasonal pricing coming.** Once rates change by season, guests will
want to see the price before booking. The quote uses the same `StayPriceCalculator` as the
booking itself, so the quoted price and the booked price always agree.
`SeasonalPricingTest` checks this.

**Safe by design.** It is a read-only `GET`, so calling it any number of times changes
nothing. It uses the same overlap rule as the booking endpoint, so "available" means the
booking will not get a `409` at that moment. Another guest may still book first; the
booking endpoint has the final say.
