import { useEffect, useMemo, useState } from 'react'
import { useLocation, useNavigate, Navigate } from 'react-router-dom'
import Typography from '@mui/material/Typography'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Divider from '@mui/material/Divider'
import Alert from '@mui/material/Alert'
import Chip from '@mui/material/Chip'
import FormControl from '@mui/material/FormControl'
import FormLabel from '@mui/material/FormLabel'
import RadioGroup from '@mui/material/RadioGroup'
import FormControlLabel from '@mui/material/FormControlLabel'
import Radio from '@mui/material/Radio'
import LinearProgress from '@mui/material/LinearProgress'
import TimerIcon from '@mui/icons-material/Timer'
import { payOrder, formatPln, formatDateTime, ApiError, type BookingResponse } from '../api'

interface ShowingContext {
  movieTitle: string
  hallName: string
  startTime: string
  version: string
}
interface CheckoutState {
  booking: BookingResponse
  showing: ShowingContext
}

export default function CheckoutPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const state = location.state as CheckoutState | null

  // Anchor the countdown to the moment the hold was received (timezone-safe).
  const [deadline] = useState(() =>
    state ? Date.now() + state.booking.expiresInSeconds * 1000 : 0,
  )
  const [remaining, setRemaining] = useState(() =>
    state ? state.booking.expiresInSeconds : 0,
  )
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [method, setMethod] = useState('BLIK')
  const [paying, setPaying] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const expired = remaining <= 0

  useEffect(() => {
    if (!state) return
    const tick = () => setRemaining(Math.max(0, Math.round((deadline - Date.now()) / 1000)))
    tick()
    const id = setInterval(tick, 1000)
    return () => clearInterval(id)
  }, [deadline, state])

  const totalSeconds = state?.booking.expiresInSeconds ?? 1
  const progress = useMemo(
    () => Math.min(100, Math.max(0, (remaining / totalSeconds) * 100)),
    [remaining, totalSeconds],
  )

  if (!state) return <Navigate to="/" replace />

  const { booking, showing } = state
  const mm = String(Math.floor(remaining / 60)).padStart(2, '0')
  const ss = String(remaining % 60).padStart(2, '0')
  const emailValid = /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)
  const canPay = !expired && !paying && name.trim().length > 0 && emailValid

  const pay = async () => {
    setPaying(true)
    setError(null)
    try {
      const payment = await payOrder(booking.orderId, name.trim(), email.trim(), method)
      navigate('/ticket', { state: { payment, showing } })
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        setRemaining(0)
        setError('Rezerwacja wygasła. Wróć i wybierz miejsca ponownie.')
      } else {
        setError((e as Error).message)
      }
    } finally {
      setPaying(false)
    }
  }

  return (
    <Box sx={{ maxWidth: 720, mx: 'auto' }}>
      <Typography variant="h4" gutterBottom>
        Podsumowanie i płatność
      </Typography>

      <Paper
        variant="outlined"
        sx={{
          p: 2,
          mb: 3,
          borderColor: expired ? 'error.main' : 'secondary.main',
        }}
      >
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
          <TimerIcon color={expired ? 'error' : 'secondary'} />
          <Typography variant="h5" color={expired ? 'error' : 'secondary.main'}>
            {expired ? 'Czas minął' : `${mm}:${ss}`}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {expired ? 'rezerwacja zwolniona' : 'do końca rezerwacji miejsc'}
          </Typography>
        </Stack>
        <LinearProgress
          variant="determinate"
          value={progress}
          color={expired ? 'error' : 'secondary'}
          sx={{ mt: 1.5, height: 6, borderRadius: 3 }}
        />
      </Paper>

      {expired && (
        <Alert
          severity="warning"
          sx={{ mb: 3 }}
          action={
            <Button color="inherit" size="small" onClick={() => navigate(-1)}>
              Wybierz ponownie
            </Button>
          }
        >
          Blokada miejsc wygasła — miejsca zostały zwolnione (timeout, scenariusz 4a).
        </Alert>
      )}

      <Paper variant="outlined" sx={{ p: 3, mb: 3 }}>
        <Typography variant="h6">{showing.movieTitle}</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          {showing.hallName} · {showing.version} · {formatDateTime(showing.startTime)}
        </Typography>
        <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap', mb: 2 }}>
          {booking.seats.map((s) => (
            <Chip key={s.seatId} label={`${s.label} · ${formatPln(s.price)}`} />
          ))}
        </Stack>
        <Divider sx={{ my: 2 }} />
        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
          <Typography variant="h6">Razem</Typography>
          <Typography variant="h5" color="secondary.main">{formatPln(booking.total)}</Typography>
        </Stack>
      </Paper>

      <Paper variant="outlined" sx={{ p: 3 }}>
        <Typography variant="h6" gutterBottom>Dane do biletu (gość)</Typography>
        <Stack spacing={2}>
          <TextField
            label="Imię i nazwisko"
            value={name}
            onChange={(e) => setName(e.target.value)}
            disabled={expired}
            fullWidth
          />
          <TextField
            label="E-mail"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            error={email.length > 0 && !emailValid}
            helperText={email.length > 0 && !emailValid ? 'Nieprawidłowy adres e-mail' : ' '}
            disabled={expired}
            fullWidth
          />
          <FormControl disabled={expired}>
            <FormLabel>Metoda płatności</FormLabel>
            <RadioGroup row value={method} onChange={(e) => setMethod(e.target.value)}>
              <FormControlLabel value="BLIK" control={<Radio />} label="BLIK" />
              <FormControlLabel value="CARD" control={<Radio />} label="Karta" />
              <FormControlLabel value="TRANSFER" control={<Radio />} label="Przelew" />
            </RadioGroup>
          </FormControl>

          {error && <Alert severity="error">{error}</Alert>}

          <Button variant="contained" size="large" disabled={!canPay} onClick={pay}>
            {paying ? 'Przetwarzanie…' : `Zapłać ${formatPln(booking.total)}`}
          </Button>
          <Typography variant="caption" color="text.secondary">
            Płatność jest symulowana na potrzeby POC — transakcja zawsze kończy się sukcesem.
          </Typography>
        </Stack>
      </Paper>
    </Box>
  )
}
