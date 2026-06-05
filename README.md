# KinoPOC — System zakupu biletów kinowych (POC)

A minimal proof-of-concept for the **ticket reservation & payment** flow from the
`specs.pdf` architecture (UC-01). It demonstrates the headline requirement —
**temporary seat blocking with no double-booking** — plus a mocked payment and a
QR ticket. Everything else from the spec (auth/JWT, admin panel, scanner,
real payment, e-mail/SMS) is intentionally out of scope or mocked.

## The user flow

1. **Repertuar** — browse showings (movie, hall, time, price, free seats).
2. **Mapa sali** — pick seats on an interactive, colour-coded hall map.
3. **Blokada** — selected seats are held with a countdown timer.
4. **Płatność** — guest checkout (name + e-mail), mocked payment (always succeeds).
5. **Bilet** — a QR ticket is issued per seat and rendered on screen.

## Architecture

- **Backend** (`cinema-backend`) — Spring Boot 4 / Java 26, layered into
  `domain` · `application` (services) · `web` (REST) · `config`. H2 in-memory DB
  seeded on startup.
- **Frontend** (`cinema-frontend/cinema-frontend`) — React 19 + Vite + MUI,
  4 screens wired with React Router.

### Seat-blocking guarantee (the important bit)

`SeatReservation` carries a unique `(showing_id, seat_id)` constraint. Two
concurrent attempts to hold the same seat cannot both commit — the loser's
`INSERT` violates the constraint and the API returns **409**
(`BookingService#blockSeats`). Expired holds are deleted (lazily before each
booking and by a scheduled sweeper), freeing the seat again. The hold duration
is configurable via `cinema.reservation.hold-seconds` (default 120).

## Run it

### Docker (showcase)

```bash
docker compose up --build
# open http://localhost:3000
```

Frontend is served by nginx, which proxies `/api` to the backend (same origin).

### Local dev

```bash
# backend (needs JDK 26)
cd cinema-backend && ./mvnw spring-boot:run        # :8080

# frontend (needs bun)
cd cinema-frontend/cinema-frontend && bun install && bun run dev   # :5173, proxies /api → :8080
```

## API

| Method | Path                          | Purpose                                  |
|--------|-------------------------------|------------------------------------------|
| GET    | `/api/showings`               | List showings (`?movie=` filter)         |
| GET    | `/api/showings/{id}/seats`    | Hall map + per-seat availability         |
| POST   | `/api/bookings`               | Block seats (→ 409 if taken)             |
| POST   | `/api/orders/{id}/pay`        | Mock pay → issue QR tickets (→ 409 if hold expired) |

## Tests

```bash
cd cinema-backend && ./mvnw test
```

`BookingServiceTest` proves the no-double-booking invariant.
