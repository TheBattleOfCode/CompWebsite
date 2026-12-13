import {
	Alert,
	Card,
	CardContent,
	Checkbox,
	FormControlLabel,
	Grid,
	Paper,
	Stack,
	Table,
	TableBody,
	TableCell,
	TableContainer,
	TableHead,
	TablePagination,
	TableRow,
	TextField,
	Typography,
} from '@mui/material';
import PropTypes from 'prop-types';
import { useState } from 'react';
import { useSelector } from 'react-redux';

import { ErrorAlert, Loading, PageHeader } from '../components/common';
import { selectCurrentUser } from '../features/auth/authSlice';
import { useGetAdminStatsQuery, useGetAdminUsersQuery, useUpdateUserRolesMutation } from '../services/api';
import { getErrorMessage } from '../utils/errors';

function StatCard({ label, value }) {
	return (
		<Card>
			<CardContent>
				<Typography variant="h4">{value ?? '—'}</Typography>
				<Typography color="text.secondary">{label}</Typography>
			</CardContent>
		</Card>
	);
}

StatCard.propTypes = { label: PropTypes.string.isRequired, value: PropTypes.number };

const GRANTABLE = [
	{ role: 'ROLE_MODERATOR', label: 'Moderator' },
	{ role: 'ROLE_ADMIN', label: 'Admin' },
];

function RoleToggles({ user, isSelf, onChange, disabled }) {
	return (
		<Stack direction="row">
			{GRANTABLE.map(({ role, label }) => {
				const checked = user.roles.includes(role);
				const lockedOn = isSelf && role === 'ROLE_ADMIN';
				return (
					<FormControlLabel
						key={role}
						label={label}
						control={
							<Checkbox
								checked={checked}
								disabled={disabled || lockedOn}
								onChange={() => {
									const next = checked ? user.roles.filter((r) => r !== role) : [...user.roles, role];
									onChange(next);
								}}
							/>
						}
					/>
				);
			})}
		</Stack>
	);
}

RoleToggles.propTypes = {
	user: PropTypes.object.isRequired,
	isSelf: PropTypes.bool.isRequired,
	onChange: PropTypes.func.isRequired,
	disabled: PropTypes.bool,
};

export default function AdminPage() {
	const me = useSelector(selectCurrentUser);
	const [query, setQuery] = useState('');
	const [page, setPage] = useState(0);
	const [size, setSize] = useState(20);
	const { data: stats } = useGetAdminStatsQuery();
	const { data, error, isLoading } = useGetAdminUsersQuery({ q: query.trim(), page, size });
	const [updateRoles, { isLoading: saving, error: saveError }] = useUpdateUserRolesMutation();

	const rows = data?.data ?? [];

	return (
		<>
			<PageHeader title="Admin" subtitle="Site activity and user roles." />
			<Grid container spacing={2} sx={{ mb: 4 }}>
				{[
					['Users', stats?.users],
					['Moderators', stats?.moderators],
					['Admins', stats?.admins],
					['Problems', stats?.problems],
					['Submissions', stats?.submissions],
					['Correct submissions', stats?.correct_submissions],
				].map(([label, value]) => (
					<Grid item xs={6} sm={4} md={2} key={label}>
						<StatCard label={label} value={value} />
					</Grid>
				))}
			</Grid>

			<Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={2} sx={{ mb: 2 }}>
				<Typography variant="h5" component="h2">
					Users
				</Typography>
				<TextField
					size="small"
					label="Search username or email"
					value={query}
					onChange={(e) => {
						setQuery(e.target.value);
						setPage(0);
					}}
				/>
			</Stack>
			<Alert severity="info" sx={{ mb: 2 }}>
				Changing someone’s roles signs them out, so their next sign-in picks up the new roles.
			</Alert>
			{saveError && <Alert severity="error">{getErrorMessage(saveError)}</Alert>}
			<ErrorAlert error={error} fallback="Could not load users." />
			{isLoading ? (
				<Loading />
			) : (
				<Paper variant="outlined">
					<TableContainer>
						<Table aria-label="Users" size="small">
							<TableHead>
								<TableRow>
									<TableCell>Username</TableCell>
									<TableCell>Email</TableCell>
									<TableCell align="right">Points</TableCell>
									<TableCell>Roles</TableCell>
								</TableRow>
							</TableHead>
							<TableBody>
								{rows.map((user) => (
									<TableRow key={user.id}>
										<TableCell>{user.username}</TableCell>
										<TableCell>{user.email}</TableCell>
										<TableCell align="right">{user.total_score}</TableCell>
										<TableCell>
											<RoleToggles
												user={user}
												isSelf={user.id === me?.id}
												disabled={saving}
												onChange={(roles) => updateRoles({ id: user.id, roles })}
											/>
										</TableCell>
									</TableRow>
								))}
							</TableBody>
						</Table>
					</TableContainer>
					<TablePagination
						component="div"
						count={data?.total_count ?? 0}
						page={page}
						onPageChange={(e, next) => setPage(next)}
						rowsPerPage={size}
						onRowsPerPageChange={(e) => {
							setSize(Number(e.target.value));
							setPage(0);
						}}
						rowsPerPageOptions={[10, 20, 50]}
					/>
				</Paper>
			)}
		</>
	);
}
