// Typed client for the cinema backend. All calls go through the `/api` origin,
// proxied to Spring Boot in dev and via nginx in the Docker build.

export type SeatType = 'STANDARD' | 'VIP' | 'ACCESSIBLE'

export interface ShowingSummary {
  id: string
  movieTitle: string
  durationMin: number
  category: string
  hallName: string
  startTime: string
  version: string
  basePrice: number
  freeSeats: number
}

export interface SeatDto {
  id: string
  rowLabel: string
  number: number
  label: string
  type: SeatType
  price: number
  available: boolean
}

export interface SeatMapResponse {
  showingId: string
  movieTitle: string
  hallName: string
  startTime: string
  version: string
  seats: SeatDto[]
}

export interface HeldSeat {
  seatId: string
  label: string
  price: number
}

export interface BookingResponse {
  orderId: string
  expiresAt: string
  expiresInSeconds: number
  total: number
  seats: HeldSeat[]
}

export interface TicketDto {
  seatLabel: string
  qrCode: string
}

export interface PaymentResponse {
  orderId: string
  status: string
  tickets: TicketDto[]
}

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`/api${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...init,
  })
  if (!res.ok) {
    let message = res.statusText
    try {
      const body = await res.json()
      if (body?.message) message = body.message
    } catch {
      /* non-JSON error body */
    }
    throw new ApiError(res.status, message)
  }
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T)
}

export const getShowings = (movie?: string) =>
  request<ShowingSummary[]>(`/showings${movie ? `?movie=${encodeURIComponent(movie)}` : ''}`)

export const getSeatMap = (showingId: string) =>
  request<SeatMapResponse>(`/showings/${showingId}/seats`)

export const createBooking = (showingId: string, seatIds: string[]) =>
  request<BookingResponse>('/bookings', {
    method: 'POST',
    body: JSON.stringify({ showingId, seatIds }),
  })

export const payOrder = (
  orderId: string,
  customerName: string,
  customerEmail: string,
  method: string,
) =>
  request<PaymentResponse>(`/orders/${orderId}/pay`, {
    method: 'POST',
    body: JSON.stringify({ customerName, customerEmail, method }),
  })

export const formatPln = (value: number) =>
  new Intl.NumberFormat('pl-PL', { style: 'currency', currency: 'PLN' }).format(value)

export const formatDateTime = (iso: string) =>
  new Intl.DateTimeFormat('pl-PL', {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(iso))
