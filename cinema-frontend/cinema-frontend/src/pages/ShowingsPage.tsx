import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Typography from '@mui/material/Typography'
import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import CardActions from '@mui/material/CardActions'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import CircularProgress from '@mui/material/CircularProgress'
import Alert from '@mui/material/Alert'
import EventSeatIcon from '@mui/icons-material/EventSeat'
import AccessTimeIcon from '@mui/icons-material/AccessTime'
import { getShowings, formatPln, formatDateTime, type ShowingSummary } from '../api'

export default function ShowingsPage() {
  const navigate = useNavigate()
  const [showings, setShowings] = useState<ShowingSummary[]>([])
  const [filter, setFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    getShowings()
      .then((data) => active && setShowings(data))
      .catch((e) => active && setError(e.message))
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [])

  const visible = showings.filter((s) =>
    s.movieTitle.toLowerCase().includes(filter.toLowerCase()),
  )

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', mt: 8 }}>
        <CircularProgress />
      </Box>
    )
  }

  return (
    <Box>
      <Typography variant="h4" gutterBottom>
        Repertuar
      </Typography>
      <Typography variant="body1" color="text.secondary" sx={{ mb: 3 }}>
        Wybierz seans, aby przejść do wyboru miejsc.
      </Typography>

      <TextField
        label="Filtruj po tytule"
        value={filter}
        onChange={(e) => setFilter(e.target.value)}
        size="small"
        sx={{ mb: 3, maxWidth: 360 }}
        fullWidth
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Box
        sx={{
          display: 'grid',
          gap: 2,
          gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: '1fr 1fr 1fr' },
        }}
      >
        {visible.map((s) => {
          const soldOut = s.freeSeats === 0
          return (
            <Card key={s.id} variant="outlined" sx={{ display: 'flex', flexDirection: 'column' }}>
              <CardContent sx={{ flexGrow: 1 }}>
                <Stack direction="row" spacing={1} sx={{ mb: 1 }}>
                  <Chip label={s.category} size="small" color="secondary" variant="outlined" />
                  <Chip label={s.version} size="small" variant="outlined" />
                </Stack>
                <Typography variant="h6">{s.movieTitle}</Typography>
                <Stack direction="row" spacing={2} sx={{ mt: 1, color: 'text.secondary' }}>
                  <Stack direction="row" spacing={0.5} sx={{ alignItems: 'center' }}>
                    <AccessTimeIcon fontSize="small" />
                    <Typography variant="body2">{formatDateTime(s.startTime)}</Typography>
                  </Stack>
                </Stack>
                <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                  {s.hallName} · {s.durationMin} min
                </Typography>
                <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mt: 1.5 }}>
                  <EventSeatIcon fontSize="small" color={soldOut ? 'disabled' : 'success'} />
                  <Typography variant="body2" color={soldOut ? 'error' : 'text.secondary'}>
                    {soldOut ? 'Brak miejsc' : `Wolne miejsca: ${s.freeSeats}`}
                  </Typography>
                </Stack>
              </CardContent>
              <CardActions sx={{ justifyContent: 'space-between', px: 2, pb: 2 }}>
                <Typography variant="h6" color="secondary.main">
                  {formatPln(s.basePrice)}
                </Typography>
                <Button
                  variant="contained"
                  disabled={soldOut}
                  onClick={() => navigate(`/showings/${s.id}/seats`)}
                >
                  Wybierz miejsca
                </Button>
              </CardActions>
            </Card>
          )
        })}
      </Box>
    </Box>
  )
}
