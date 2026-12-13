import { Alert, Box, Button, Card, CardContent, Link, Stack, TextField, Typography } from '@mui/material';
import { useState } from 'react';
import { useSelector } from 'react-redux';
import { Navigate, Link as RouterLink, useNavigate } from 'react-router-dom';

import { selectCurrentUser } from '../features/auth/authSlice';
import { useSignupMutation } from '../services/api';
import { getErrorMessage, getFieldErrors } from '../utils/errors';
import { validateRegistration } from '../utils/validation';

export default function RegisterPage() {
	const user = useSelector(selectCurrentUser);
	const navigate = useNavigate();
	const [signup, { isLoading, error }] = useSignupMutation();
	const [form, setForm] = useState({ username: '', email: '', password: '', confirm: '' });
	const [touched, setTouched] = useState(false);

	if (user) {
		return <Navigate to="/problems" replace />;
	}

	const clientErrors = touched ? validateRegistration(form) : {};
	const serverErrors = getFieldErrors(error);
	const fieldError = (field) => clientErrors[field] || serverErrors[field];

	const handleSubmit = async (event) => {
		event.preventDefault();
		setTouched(true);
		if (Object.keys(validateRegistration(form)).length > 0) {
			return;
		}
		try {
			await signup({
				username: form.username.trim(),
				email: form.email.trim(),
				password: form.password,
			}).unwrap();
			navigate('/login', { state: { registered: true } });
		} catch {
			// Shown from the mutation state.
		}
	};

	const update = (field) => (event) => setForm({ ...form, [field]: event.target.value });

	return (
		<Box sx={{ display: 'flex', justifyContent: 'center', mt: { xs: 2, sm: 6 } }}>
			<Card sx={{ width: '100%', maxWidth: 460 }}>
				<CardContent sx={{ p: 4 }}>
					<Typography variant="h5" component="h1" gutterBottom>
						Create an account
					</Typography>
					<Typography color="text.secondary" sx={{ mb: 3 }}>
						Solve problems, earn points, climb the standings.
					</Typography>
					{error && Object.keys(serverErrors).length === 0 && (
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
							error={Boolean(fieldError('username'))}
							helperText={fieldError('username')}
							required
						/>
						<TextField
							label="Email"
							type="email"
							value={form.email}
							onChange={update('email')}
							autoComplete="email"
							error={Boolean(fieldError('email'))}
							helperText={fieldError('email')}
							required
						/>
						<TextField
							label="Password"
							type="password"
							value={form.password}
							onChange={update('password')}
							autoComplete="new-password"
							error={Boolean(fieldError('password'))}
							helperText={fieldError('password')}
							required
						/>
						<TextField
							label="Confirm password"
							type="password"
							value={form.confirm}
							onChange={update('confirm')}
							autoComplete="new-password"
							error={Boolean(fieldError('confirm'))}
							helperText={fieldError('confirm')}
							required
						/>
						<Button type="submit" variant="contained" size="large" disabled={isLoading}>
							{isLoading ? 'Creating account…' : 'Create account'}
						</Button>
					</Stack>
					<Typography variant="body2" sx={{ mt: 3 }}>
						Already registered?{' '}
						<Link component={RouterLink} to="/login">
							Sign in
						</Link>
					</Typography>
				</CardContent>
			</Card>
		</Box>
	);
}
