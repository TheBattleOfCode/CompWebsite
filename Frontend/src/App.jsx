import { Container, CssBaseline } from '@mui/material';
import { ThemeProvider } from '@mui/material/styles';
import { useMemo, useState } from 'react';
import { useSelector } from 'react-redux';
import { Navigate, Route, Routes } from 'react-router-dom';

import Navbar from './components/Navbar';
import RequireAuth from './components/RequireAuth';
import { selectCurrentUser } from './features/auth/authSlice';
import AdminPage from './pages/AdminPage';
import LoginPage from './pages/LoginPage';
import NotFoundPage from './pages/NotFoundPage';
import ProblemEditorPage from './pages/ProblemEditorPage';
import ProblemPage from './pages/ProblemPage';
import ProblemsPage from './pages/ProblemsPage';
import ProfilePage from './pages/ProfilePage';
import RegisterPage from './pages/RegisterPage';
import StandingsPage from './pages/StandingsPage';
import SubmissionsPage from './pages/SubmissionsPage';
import { buildTheme } from './theme';

const STAFF = ['ROLE_MODERATOR', 'ROLE_ADMIN'];

function initialMode() {
	const saved = localStorage.getItem('themeMode');
	if (saved === 'light' || saved === 'dark') {
		return saved;
	}
	return window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

export default function App() {
	const [mode, setMode] = useState(initialMode);
	const theme = useMemo(() => buildTheme(mode), [mode]);
	const user = useSelector(selectCurrentUser);

	const toggleMode = () => {
		const next = mode === 'light' ? 'dark' : 'light';
		setMode(next);
		localStorage.setItem('themeMode', next);
	};

	const authed = (element, roles) => <RequireAuth roles={roles}>{element}</RequireAuth>;

	return (
		<ThemeProvider theme={theme}>
			<CssBaseline />
			<Navbar themeMode={mode} onToggleTheme={toggleMode} />
			<Container component="main" maxWidth="lg" sx={{ py: 4 }}>
				<Routes>
					<Route path="/" element={<Navigate to={user ? '/problems' : '/login'} replace />} />
					<Route path="/login" element={<LoginPage />} />
					<Route path="/register" element={<RegisterPage />} />

					<Route path="/problems" element={authed(<ProblemsPage />)} />
					<Route path="/problems/new" element={authed(<ProblemEditorPage />, STAFF)} />
					<Route path="/problems/:id" element={authed(<ProblemPage />)} />
					<Route path="/problems/:id/edit" element={authed(<ProblemEditorPage />, STAFF)} />
					<Route path="/standings" element={authed(<StandingsPage />)} />
					<Route path="/submissions" element={authed(<SubmissionsPage />)} />
					<Route path="/profile" element={authed(<ProfilePage />)} />
					<Route path="/users/:username" element={authed(<ProfilePage />)} />
					<Route path="/admin" element={authed(<AdminPage />, ['ROLE_ADMIN'])} />

					{/* Paths from the previous version of the app */}
					<Route path="/home" element={<Navigate to="/problems" replace />} />
					<Route path="/createProb" element={<Navigate to="/problems/new" replace />} />

					<Route path="*" element={<NotFoundPage />} />
				</Routes>
			</Container>
		</ThemeProvider>
	);
}
