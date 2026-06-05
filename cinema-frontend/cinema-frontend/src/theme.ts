import { createTheme } from '@mui/material/styles'

// Dark theme echoing the spec deck: near-black plum background, red + gold accents.
const theme = createTheme({
  palette: {
    mode: 'dark',
    background: {
      default: '#1a1424',
      paper: '#241b30',
    },
    primary: { main: '#e0142f' },   // red
    secondary: { main: '#f2c14e' },  // gold
  },
  shape: { borderRadius: 10 },
  typography: {
    fontFamily: '"Inter", "Roboto", "Helvetica", "Arial", sans-serif',
    h4: { fontWeight: 700 },
    h5: { fontWeight: 700 },
  },
})

export default theme
