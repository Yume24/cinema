import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import Typography from '@mui/material/Typography'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import Paper from '@mui/material/Paper'
import CircularProgress from '@mui/material/CircularProgress'
import Alert from '@mui/material/Alert'
import Snackbar from '@mui/material/Snackbar'
import Divider from '@mui/material/Divider'
import { useTheme } from '@mui/material/styles'
import {
  getSeatMap,
  createBooking,
  formatPln,
  formatDateTime,
  ApiError,
  type SeatDto,
  type SeatMapResponse,
} from '../api'

export default function SeatMapPage() {
  const { showingId = '' } = useParams()
  const navigate = useNavigate()
  const theme = useTheme()

  const [map, setMap] = useState<SeatMapResponse | null>(null)
  const [selected, setSelected] = useState<Set<string>>(new Set())
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [toast, setToast] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const load = () => {
    setLoading(true)
    getSeatMap(showingId)
      .then(setMap)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }

  useEffect(load, [showingId])

  const selectedSeats = useMemo(
    () => (map ? map.seats.filter((s) => selected.has(s.id)) : []),
    [map, selected],
  )
  const total = selectedSeats.reduce((sum, s) => sum + s.price, 0)

  const toggle = (seat: SeatDto) => {
    if (!seat.available) return
    setSelected((prev) => {
      const next = new Set(prev)
      next.has(seat.id) ? next.delete(seat.id) : next.add(seat.id)
      return next
    })
  }

  const seatColor = (seat: SeatDto): { bg: string; border: string; color: string } => {
    if (selected.has(seat.id))
      return { bg: theme.palette.primary.main, border: theme.palette.primary.main, color: '#fff' }
    if (!seat.available)
      return { bg: theme.palette.action.disabledBackground, border: 'transparent', color: theme.palette.text.disabled }
    if (seat.type === 'VIP')
      return { bg: 'transparent', border: theme.palette.secondary.main, color: theme.palette.secondary.main }
    if (seat.type === 'ACCESSIBLE')
      return { bg: 'transparent', border: theme.palette.info.main, color: theme.palette.info.main }
    return { bg: 'transparent', border: theme.palette.text.secondary, color: theme.palette.text.primary }
  }

  const block = async () => {
    setSubmitting(true)
    try {
      const booking = await createBooking(showingId, [...selected])
      navigate('/checkout', {
        state: {
          booking,
          showing: map && {
            movieTitle: map.movieTitle,
            hallName: map.hallName,
            startTime: map.startTime,
            version: map.version,
          },
        },
      })
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        setToast('Wybrane miejsce zostało właśnie zajęte. Odśwież i wybierz inne.')
        setSelected(new Set())
        load()
      } else {
        setToast((e as Error).message)
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', mt: 8 }}>
        <CircularProgress />
      </Box>
    )
  }
  if (error || !map) {
    return <Alert severity="error">{error ?? 'Nie znaleziono seansu'}</Alert>
  }

  // Group seats by row label, preserving backend order.
  const rows = new Map<string, SeatDto[]>()
  for (const seat of map.seats) {
    if (!rows.has(seat.rowLabel)) rows.set(seat.rowLabel, [])
    rows.get(seat.rowLabel)!.push(seat)
  }

  return (
    <Box>
      <Button onClick={() => navigate('/')} sx={{ mb: 1 }}>← Repertuar</Button>
      <Typography variant="h4">{map.movieTitle}</Typography>
      <Typography variant="body1" color="text.secondary" sx={{ mb: 3 }}>
        {map.hallName} · {map.version} · {formatDateTime(map.startTime)}
      </Typography>

      <Paper variant="outlined" sx={{ p: { xs: 2, sm: 4 }, overflowX: 'auto' }}>
        <Box
          sx={{
            mx: 'auto',
            mb: 3,
            width: '70%',
            textAlign: 'center',
            py: 0.5,
            borderRadius: 1,
            background: 'linear-gradient(180deg, rgba(242,193,78,0.4), transparent)',
            color: 'text.secondary',
            letterSpacing: 4,
            fontSize: 12,
          }}
        >
          EKRAN
        </Box>

        <Stack spacing={1} sx={{ alignItems: 'center' }}>
          {[...rows.entries()].map(([rowLabel, seats]) => (
            <Stack key={rowLabel} direction="row" spacing={1} sx={{ alignItems: 'center' }}>
              <Box sx={{ width: 20, textAlign: 'center', color: 'text.secondary', fontSize: 12 }}>
                {rowLabel}
              </Box>
              {seats.map((seat) => {
                const c = seatColor(seat)
                return (
                  <Box
                    key={seat.id}
                    onClick={() => toggle(seat)}
                    title={`${seat.label} · ${seat.type} · ${formatPln(seat.price)}`}
                    sx={{
                      width: 30,
                      height: 30,
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      fontSize: 11,
                      borderRadius: '6px 6px 3px 3px',
                      border: '2px solid',
                      bgcolor: c.bg,
                      borderColor: c.border,
                      color: c.color,
                      cursor: seat.available ? 'pointer' : 'not-allowed',
                      userSelect: 'none',
                      transition: 'transform 0.08s',
                      '&:hover': seat.available ? { transform: 'translateY(-2px)' } : {},
                    }}
                  >
                    {seat.number}
                  </Box>
                )
              })}
            </Stack>
          ))}
        </Stack>

        <Divider sx={{ my: 3 }} />
        <Stack direction="row" spacing={3} useFlexGap sx={{ flexWrap: 'wrap', justifyContent: 'center' }}>
          <Legend color={theme.palette.text.secondary}>Standard</Legend>
          <Legend color={theme.palette.secondary.main}>VIP</Legend>
          <Legend color={theme.palette.info.main}>Dla niepełnosprawnych</Legend>
          <Legend color={theme.palette.primary.main} filled>Wybrane</Legend>
          <Legend color={theme.palette.action.disabledBackground} filled>Zajęte</Legend>
        </Stack>
      </Paper>

      <Paper
        variant="outlined"
        sx={{
          mt: 3,
          p: 2,
          display: 'flex',
          flexWrap: 'wrap',
          gap: 2,
          alignItems: 'center',
          justifyContent: 'space-between',
        }}
      >
        <Box>
          <Typography variant="body2" color="text.secondary">
            Wybrane miejsca: {selectedSeats.map((s) => s.label).join(', ') || '—'}
          </Typography>
          <Typography variant="h5" color="secondary.main">
            {formatPln(total)}
          </Typography>
        </Box>
        <Button
          variant="contained"
          size="large"
          disabled={selected.size === 0 || submitting}
          onClick={block}
        >
          {submitting ? 'Blokowanie…' : `Zablokuj i przejdź dalej (${selected.size})`}
        </Button>
      </Paper>

      <Snackbar
        open={!!toast}
        autoHideDuration={4000}
        onClose={() => setToast(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
      >
        <Alert severity="warning" onClose={() => setToast(null)} variant="filled">
          {toast}
        </Alert>
      </Snackbar>
    </Box>
  )
}

function Legend({ color, filled, children }: { color: string; filled?: boolean; children: ReactNode }) {
  return (
    <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
      <Box
        sx={{
          width: 18,
          height: 18,
          borderRadius: '4px 4px 2px 2px',
          border: '2px solid',
          borderColor: color,
          bgcolor: filled ? color : 'transparent',
        }}
      />
      <Typography variant="body2" color="text.secondary">{children}</Typography>
    </Stack>
  )
}
