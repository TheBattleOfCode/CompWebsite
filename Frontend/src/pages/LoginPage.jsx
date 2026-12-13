import { Alert, Box, Button, Card, CardContent, Link, Stack, TextField, Typography } from '@mui/material';
import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { Navigate, Link as RouterLink, useLocation, useNavigate } from 'react-router-dom';

import { loggedIn, selectCurrentUser, sessionFromSignin } from '../features/auth/authSlice';
import { useSigninMutation } from '../services/api';
import { getErrorMessage } from '../utils/errors';

export default function LoginPage() {
	const user = useSelector(selectCurrentUser);
	const location = useLocation();
	const navigate = useNavigate();
	const dispatch = useDispatch();
	const [signin, { isLoading, error }] = useSigninMutation();
	const [form, setForm] = useState({ username: '', password: '' });

	const target = location.state?.from || '/problems';
	if (user) {
		return <Navigate to={target} replace />;
	}

	const handleSubmit = async (event) => {
		event.preventDefault();
		try {
			const response = await signin({ username: form.username.trim(), password: form.password }).unwrap();
			dispatch(loggedIn(sessionFromSignin(response)));
			navigate(target, { replace: true });
		} catch {
			// The error is shown from the mutation state.
		}
	};

	const update = (field) => (event) => setForm({ ...form, [field]: event.target.value });

	return (
		<Box sx={{ display: 'flex', justifyContent: 'center', mt: { xs: 2, sm: 6 } }}>
			<Card sx={{ width: '100%', maxWidth: 420 }}>
				<CardContent sx={{ p: 4 }}>
					<Typography variant="h5" component="h1" gutterBottom>
						Sign in
					</Typography>
					<Typography color="text.secondary" sx={{ mb: 3 }}>
						Welcome back to Battle of Code.
					</Typography>
					{location.state?.registered && (
						<Alert severity="success" sx={{ mb: 2 }}>
							Account created. You can sign in now.
						</Alert>
					)}
					{error && (
						<Alert severity="error" sx={{ mb: 2 }}>
							{getErrorMessage(error)}
						</Alert>
					)}
					<Stack component="form" spacing={2} onSubmit={handleSubmit} noValidate>
						<TextField
							label="Username"
							value={form.username}
							onChange={update('username')}
							autoComplete="username"
							required
						/>
						<TextField
							label="Password"
							type="password"
							value={form.password}
							onChange={update('password')}
							autoComplete="current-password"
							required
						/>
						<Button
							type="submit"
							variant="contained"
							size="large"
							disabled={isLoading || !form.username.trim() || !form.password}
						>
							{isLoading ? 'Signing in…' : 'Sign in'}
						</Button>
					</Stack>
					<Typography variant="body2" sx={{ mt: 3 }}>
						New here?{' '}
						<Link component={RouterLink} to="/register">
							Create an account
						</Link>
					</Typography>
				</CardContent>
			</Card>
		</Box>
	);
}
