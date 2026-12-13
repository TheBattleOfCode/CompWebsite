import {
	Alert,
	Autocomplete,
	Avatar,
	Box,
	Button,
	Card,
	CardContent,
	Chip,
	Grid,
	Stack,
	TextField,
	Typography,
} from '@mui/material';
import PropTypes from 'prop-types';
import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate, useParams } from 'react-router-dom';

import { ErrorAlert, Loading, PageHeader } from '../components/common';
import { loggedOut, selectCurrentUser } from '../features/auth/authSlice';
import {
	apiSlice,
	useChangePasswordMutation,
	useGetMeQuery,
	useGetUserProfileQuery,
	useUpdateMeMutation,
} from '../services/api';
import { COUNTRIES, countryFlag, countryName } from '../utils/countries';
import { getErrorMessage, getFieldErrors } from '../utils/errors';

function Stat({ label, value }) {
	return (
		<Box sx={{ textAlign: 'center', flex: 1 }}>
			<Typography variant="h5">{value}</Typography>
			<Typography variant="body2" color="text.secondary">
				{label}
			</Typography>
		</Box>
	);
}

Stat.propTypes = { label: PropTypes.string.isRequired, value: PropTypes.node };

function ProfileCard({ profile }) {
	return (
		<Card>
			<CardContent>
				<Stack alignItems="center" spacing={1.5}>
					<Avatar src={profile.profile_image_url || undefined} sx={{ width: 96, height: 96, fontSize: 40 }}>
						{profile.username.charAt(0).toUpperCase()}
					</Avatar>
					<Typography variant="h5">{profile.display_name || profile.username}</Typography>
					<Typography color="text.secondary">@{profile.username}</Typography>
					{profile.country_code && (
						<Typography>
							{countryFlag(profile.country_code)} {countryName(profile.country_code)}
						</Typography>
					)}
					{profile.establishment && <Typography color="text.secondary">{profile.establishment}</Typography>}
					<Stack direction="row" spacing={1}>
						{(profile.roles ?? [])
							.filter((role) => role !== 'ROLE_USER')
							.map((role) => (
								<Chip
									key={role}
									size="small"
									color="secondary"
									label={role.replace('ROLE_', '').toLowerCase()}
								/>
							))}
					</Stack>
				</Stack>
				<Stack direction="row" sx={{ mt: 3 }}>
					<Stat label="Rank" value={`#${profile.global_rank}`} />
					<Stat label="Points" value={profile.total_score} />
					<Stat label="Solved" value={profile.solved_problems} />
					<Stat label="Submissions" value={profile.total_submissions} />
				</Stack>
			</CardContent>
		</Card>
	);
}

ProfileCard.propTypes = { profile: PropTypes.object.isRequired };

function EditProfile({ me }) {
	const [updateMe, { isLoading, error, isSuccess, reset }] = useUpdateMeMutation();
	const [form, setForm] = useState({
		display_name: me.display_name ?? '',
		email: me.email ?? '',
		country_code: me.country_code ?? '',
		establishment: me.establishment ?? '',
		profile_image_url: me.profile_image_url ?? '',
	});
	const fieldErrors = getFieldErrors(error);
	const set = (field) => (event) => {
		reset();
		setForm({ ...form, [field]: event.target.value });
	};
	const fieldError = (camel, snake) => fieldErrors[camel] || fieldErrors[snake];

	const handleSubmit = async (event) => {
		event.preventDefault();
		try {
			await updateMe(form).unwrap();
		} catch {
			// Shown below.
		}
	};

	const selectedCountry = COUNTRIES.find((c) => c.code === form.country_code) ?? null;

	return (
		<Card>
			<CardContent>
				<Typography variant="h6" component="h2" gutterBottom>
					Edit profile
				</Typography>
				<Stack component="form" spacing={2} onSubmit={handleSubmit} noValidate>
					<TextField
						label="Display name"
						value={form.display_name}
						onChange={set('display_name')}
						inputProps={{ maxLength: 100 }}
						error={Boolean(fieldError('displayName', 'display_name'))}
						helperText={fieldError('displayName', 'display_name')}
					/>
					<TextField
						label="Email"
						type="email"
						value={form.email}
						onChange={set('email')}
						error={Boolean(fieldErrors.email)}
						helperText={fieldErrors.email}
					/>
					<Autocomplete
						options={COUNTRIES}
						value={selectedCountry}
						getOptionLabel={(option) => `${countryFlag(option.code)} ${option.name}`}
						isOptionEqualToValue={(option, value) => option.code === value.code}
						onChange={(e, value) => {
							reset();
							setForm({ ...form, country_code: value?.code ?? '' });
						}}
						renderInput={(params) => <TextField {...params} label="Country" />}
					/>
					<TextField
						label="School or company"
						value={form.establishment}
						onChange={set('establishment')}
						inputProps={{ maxLength: 100 }}
					/>
					<TextField
						label="Avatar image URL"
						value={form.profile_image_url}
						onChange={set('profile_image_url')}
						placeholder="https://…"
						error={Boolean(fieldError('profileImageUrl', 'profile_image_url'))}
						helperText={fieldError('profileImageUrl', 'profile_image_url')}
					/>
					{isSuccess && <Alert severity="success">Profile saved.</Alert>}
					{error && Object.keys(fieldErrors).length === 0 && (
						<Alert severity="error">{getErrorMessage(error)}</Alert>
					)}
					<Button type="submit" variant="contained" disabled={isLoading}>
						{isLoading ? 'Saving…' : 'Save'}
					</Button>
				</Stack>
			</CardContent>
		</Card>
	);
}

EditProfile.propTypes = { me: PropTypes.object.isRequired };

function ChangePassword() {
	const dispatch = useDispatch();
	const navigate = useNavigate();
	const [changePassword, { isLoading, error }] = useChangePasswordMutation();
	const [form, setForm] = useState({ current: '', next: '', confirm: '' });
	const mismatch = form.confirm !== '' && form.next !== form.confirm;

	const handleSubmit = async (event) => {
		event.preventDefault();
		try {
			await changePassword({ current_password: form.current, new_password: form.next }).unwrap();
			dispatch(loggedOut());
			dispatch(apiSlice.util.resetApiState());
			navigate('/login');
		} catch {
			// Shown below.
		}
	};

	const set = (field) => (event) => setForm({ ...form, [field]: event.target.value });

	return (
		<Card>
			<CardContent>
				<Typography variant="h6" component="h2" gutterBottom>
					Change password
				</Typography>
				<Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
					You will be signed out everywhere and asked to sign in again.
				</Typography>
				<Stack component="form" spacing={2} onSubmit={handleSubmit} noValidate>
					<TextField
						label="Current password"
						type="password"
						autoComplete="current-password"
						value={form.current}
						onChange={set('current')}
					/>
					<TextField
						label="New password"
						type="password"
						autoComplete="new-password"
						value={form.next}
						onChange={set('next')}
						helperText="Between 6 and 40 characters."
					/>
					<TextField
						label="Confirm new password"
						type="password"
						autoComplete="new-password"
						value={form.confirm}
						onChange={set('confirm')}
						error={mismatch}
						helperText={mismatch ? 'Passwords do not match.' : ' '}
					/>
					{error && <Alert severity="error">{getErrorMessage(error)}</Alert>}
					<Button
						type="submit"
						variant="outlined"
						disabled={isLoading || !form.current || form.next.length < 6 || form.next !== form.confirm}
					>
						Change password
					</Button>
				</Stack>
			</CardContent>
		</Card>
	);
}

/** Your own profile at /profile; someone else's at /users/:username. */
export default function ProfilePage() {
	const { username } = useParams();
	const currentUser = useSelector(selectCurrentUser);
	const own = !username || username.toLowerCase() === currentUser?.username.toLowerCase();

	const meQuery = useGetMeQuery(undefined, { skip: !own });
	const otherQuery = useGetUserProfileQuery(username, { skip: own });
	const { data: profile, error, isLoading } = own ? meQuery : otherQuery;

	if (isLoading) {
		return <Loading label="Loading profile…" />;
	}
	if (error) {
		return <ErrorAlert error={error} fallback="Could not load this profile." />;
	}
	if (!profile) {
		return null;
	}

	return (
		<>
			<PageHeader title={own ? 'Your profile' : profile.display_name || profile.username} />
			<Grid container spacing={3}>
				<Grid item xs={12} md={own ? 5 : 6}>
					<ProfileCard profile={profile} />
				</Grid>
				{own && (
					<Grid item xs={12} md={7}>
						<Stack spacing={3}>
							<EditProfile me={profile} />
							<ChangePassword />
						</Stack>
					</Grid>
				)}
			</Grid>
		</>
	);
}
