import { Routes, Route, Link } from 'react-router-dom'
import AppBar from '@mui/material/AppBar'
import Toolbar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import Container from '@mui/material/Container'
import Box from '@mui/material/Box'
import LocalActivityIcon from '@mui/icons-material/LocalActivity'
import ShowingsPage from './pages/ShowingsPage'
import SeatMapPage from './pages/SeatMapPage'
import CheckoutPage from './pages/CheckoutPage'
import TicketPage from './pages/TicketPage'

function App() {
  return (
    <Box sx={{ minHeight: '100vh' }}>
      <AppBar position="sticky" color="default" elevation={0} sx={{ borderBottom: 1, borderColor: 'divider' }}>
        <Toolbar>
          <LocalActivityIcon sx={{ color: 'secondary.main', mr: 1 }} />
          <Typography
            variant="h6"
            component={Link}
            to="/"
            sx={{ fontWeight: 700, color: 'inherit', textDecoration: 'none' }}
          >
            Kino<Box component="span" sx={{ color: 'primary.main' }}>POC</Box>
          </Typography>
          <Typography variant="body2" sx={{ ml: 2, color: 'text.secondary' }}>
            System zakupu biletów
          </Typography>
        </Toolbar>
      </AppBar>

      <Container maxWidth="lg" sx={{ py: 4 }}>
        <Routes>
          <Route path="/" element={<ShowingsPage />} />
          <Route path="/showings/:showingId/seats" element={<SeatMapPage />} />
          <Route path="/checkout" element={<CheckoutPage />} />
          <Route path="/ticket" element={<TicketPage />} />
        </Routes>
      </Container>
    </Box>
  )
}

export default App
