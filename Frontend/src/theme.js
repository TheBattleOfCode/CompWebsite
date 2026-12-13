import { blue, grey, purple } from '@mui/material/colors';
import { createTheme } from '@mui/material/styles';

export function buildTheme(mode) {
	const light = mode === 'light';
	return createTheme({
		palette: {
			mode,
			primary: { main: light ? blue[700] : blue[300] },
			secondary: { main: light ? purple[500] : purple[300] },
			background: light ? { default: '#f5f6f8', paper: '#ffffff' } : { default: '#121212', paper: '#1e1e1e' },
			text: light ? { primary: grey[900], secondary: grey[700] } : { primary: '#ffffff', secondary: grey[400] },
		},
		typography: {
			fontFamily: '"Source Sans Pro", "Roboto", "Helvetica", "Arial", sans-serif',
			h4: { fontWeight: 700 },
			h5: { fontWeight: 700 },
		},
		shape: { borderRadius: 8 },
		components: {
			MuiButton: { styleOverrides: { root: { textTransform: 'none', fontWeight: 600 } } },
			MuiPaper: { defaultProps: { elevation: 0 }, styleOverrides: { root: { backgroundImage: 'none' } } },
			MuiCard: { defaultProps: { variant: 'outlined' } },
		},
	});
}
