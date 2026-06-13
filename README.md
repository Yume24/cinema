# KinoPOC — System zakupu biletów kinowych (POC)

Minimalny *proof-of-concept* realizujący jeden, najważniejszy przepływ z architektury
opisanej w `specs.pdf` (UC-01): **zakup biletu**. Demonstruje kluczowy wymagany
mechanizm — **tymczasową blokadę miejsc bez możliwości podwójnej rezerwacji** —
uzupełniony o zamockowaną płatność i bilet z kodem QR. Cała reszta ze
specyfikacji (logowanie/JWT, panel administracyjny, skaner biletów, prawdziwa
płatność, e-mail/SMS) jest celowo poza zakresem lub zamockowana.

## Przepływ użytkownika

1. **Repertuar** — przeglądanie seansów (film, sala, godzina, cena, wolne miejsca).
2. **Mapa sali** — wybór miejsc na interaktywnej, kolorowanej mapie sali.
3. **Blokada** — wybrane miejsca są blokowane na czas odliczany zegarem.
4. **Płatność** — zakup jako gość (imię i nazwisko + e-mail), zamockowana płatność
   (zawsze kończy się sukcesem).
5. **Bilet** — dla każdego miejsca generowany jest bilet z kodem QR wyświetlany
   na ekranie.

## Architektura

- **Backend** (`cinema-backend`) — Spring Boot 4 / Java 26, podzielony na warstwy
  `domain` · `application` (serwisy) · `web` (REST) · `config`. Baza H2 w pamięci,
  zasilana danymi startowymi przy uruchomieniu.
- **Frontend** (`cinema-frontend/cinema-frontend`) — React 19 + Vite + MUI,
  4 ekrany spięte React Routerem.

### Gwarancja blokady miejsc (najważniejsza część)

Encja `SeatReservation` ma unikalne ograniczenie na parze `(showing_id, seat_id)`.
Dwie równoległe próby zablokowania tego samego miejsca nie mogą się obie powieść —
`INSERT` przegranego narusza ograniczenie, a API zwraca **409 Conflict**
(`BookingService#blockSeats`). To gwarancja na poziomie bazy danych, niezależna od
logiki aplikacyjnej, więc podwójna rezerwacja jest fizycznie niemożliwa.

Wygasłe blokady są usuwane (leniwie — przed każdą nową rezerwacją — oraz cyklicznie
przez zaplanowane zadanie `ReservationSweeper`), dzięki czemu miejsce znów staje się
dostępne. Czas trwania blokady jest konfigurowalny przez `cinema.reservation.hold-seconds`
(domyślnie 120 s).

## Uruchomienie

### Docker (prezentacja)

```bash
docker compose up --build
# otwórz http://localhost:3000
```

Frontend serwuje nginx, który przekierowuje `/api` do backendu (to samo źródło —
brak problemów z CORS).

### Lokalnie (dev)

```bash
# backend (wymaga JDK 26)
cd cinema-backend && ./mvnw spring-boot:run        # :8080

# frontend (wymaga bun)
cd cinema-frontend/cinema-frontend && bun install && bun run dev   # :5173, proxy /api → :8080
```

## API

| Metoda | Ścieżka                       | Przeznaczenie                                       |
|--------|-------------------------------|----------------------------------------------------|
| GET    | `/api/showings`               | Lista seansów (filtr `?movie=`)                    |
| GET    | `/api/showings/{id}/seats`    | Mapa sali + dostępność każdego miejsca             |
| POST   | `/api/bookings`               | Blokada miejsc (→ 409, jeśli zajęte)               |
| POST   | `/api/orders/{id}/pay`        | Zamockowana płatność → bilety QR (→ 409, jeśli blokada wygasła) |

## Testy

```bash
cd cinema-backend && ./mvnw test
```

Pakiet testów potwierdza najważniejszy niezmiennik systemu — brak podwójnej rezerwacji:

- **`BookingServiceTest`** — test warstwy serwisowej: druga blokada tego samego
  miejsca rzuca `SeatTakenException`.
- **`BookingFlowIntegrationTest`** — integracyjny test HTTP (MockMvc) całego przepływu:
  repertuar → mapa sali → blokada → płatność → bilety QR. Zawiera scenariusz
  podwójnej rezerwacji kończący się odpowiedzią **409**, walidację danych wejściowych
  oraz sprawdzenie, że zajęte miejsca znikają z mapy sali.
- **`ReservationExpiryIntegrationTest`** — dowodzi działania konfigurowalnego zegara:
  wygasłej blokady nie da się opłacić (**409**), a zwolnione miejsce można zablokować
  ponownie.

> Uwaga: podczas testów w logach pojawia się ostrzeżenie `23505` (naruszenie
> ograniczenia unikalności) — to *oczekiwane*. To właśnie baza danych odrzuca
> duplikat rezerwacji, czyli dokładnie ten mechanizm, który testujemy.
