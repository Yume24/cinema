import { useLocation, useNavigate, Navigate } from 'react-router-dom'
import { QRCodeSVG } from 'qrcode.react'
import Typography from '@mui/material/Typography'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Alert from '@mui/material/Alert'
import Chip from '@mui/material/Chip'
import CheckCircleIcon from '@mui/icons-material/CheckCircle'
import { formatDateTime, type PaymentResponse } from '../api'

interface ShowingContext {
  movieTitle: string
  hallName: string
  startTime: string
  version: string
}
interface TicketState {
  payment: PaymentResponse
  showing: ShowingContext
}

export default function TicketPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const state = location.state as TicketState | null

  if (!state) return <Navigate to="/" replace />

  const { payment, showing } = state

  return (
    <Box sx={{ maxWidth: 720, mx: 'auto' }}>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', mb: 1 }}>
        <CheckCircleIcon color="success" sx={{ fontSize: 40 }} />
        <Typography variant="h4">Płatność zakończona</Typography>
      </Stack>
      <Alert severity="success" sx={{ mb: 3 }}>
        Zamówienie {payment.status === 'PAID' ? 'opłacone' : payment.status}. Bilety z kodem QR
        zostały „wysłane” (symulacja e-mail/SMS) i są dostępne poniżej.
      </Alert>

      <Stack spacing={2}>
        {payment.tickets.map((ticket) => (
          <Paper
            key={ticket.qrCode}
            variant="outlined"
            sx={{
              p: 2,
              display: 'flex',
              gap: 2,
              alignItems: 'center',
              borderLeft: 4,
              borderColor: 'primary.main',
            }}
          >
            <Box sx={{ bgcolor: '#fff', p: 1, borderRadius: 1, lineHeight: 0 }}>
              <QRCodeSVG value={ticket.qrCode} size={104} />
            </Box>
            <Box sx={{ flexGrow: 1 }}>
              <Typography variant="h6">{showing.movieTitle}</Typography>
              <Typography variant="body2" color="text.secondary">
                {showing.hallName} · {showing.version}
              </Typography>
              <Typography variant="body2" color="text.secondary">
                {formatDateTime(showing.startTime)}
              </Typography>
              <Stack direction="row" spacing={1} sx={{ mt: 1 }}>
                <Chip label={`Miejsce ${ticket.seatLabel}`} color="secondary" size="small" />
                <Chip label="AKTYWNY" color="success" variant="outlined" size="small" />
              </Stack>
              <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>
                Kod: {ticket.qrCode}
              </Typography>
            </Box>
          </Paper>
        ))}
      </Stack>

      <Button variant="contained" sx={{ mt: 3 }} onClick={() => navigate('/')}>
        Powrót do repertuaru
      </Button>
    </Box>
  )
}
