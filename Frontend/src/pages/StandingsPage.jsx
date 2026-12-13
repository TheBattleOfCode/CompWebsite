import { EmojiEvents } from '@mui/icons-material';
import {
	Avatar,
	Card,
	CardContent,
	Link,
	MenuItem,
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
import { useState } from 'react';
import { useSelector } from 'react-redux';
import { Link as RouterLink } from 'react-router-dom';

import { ErrorAlert, Loading, PageHeader } from '../components/common';
import { selectCurrentUser } from '../features/auth/authSlice';
import { useGetMyRankingQuery, useGetRankingCountriesQuery, useGetRankingsQuery } from '../services/api';
import { countryFlag, countryName } from '../utils/countries';

const MEDALS = { 1: '#d4af37', 2: '#a8a9ad', 3: '#cd7f32' };

function Rank({ rank }) {
	if (MEDALS[rank]) {
		return <EmojiEvents sx={{ color: MEDALS[rank], verticalAlign: 'middle' }} aria-label={`Rank ${rank}`} />;
	}
	return <span>{rank}</span>;
}

export default function StandingsPage() {
	const me = useSelector(selectCurrentUser);
	const [country, setCountry] = useState('');
	const [page, setPage] = useState(0);
	const [size, setSize] = useState(20);
	const { data, error, isLoading, isFetching } = useGetRankingsQuery({ country, page, size });
	const { data: countries = [] } = useGetRankingCountriesQuery();
	const { data: mine } = useGetMyRankingQuery();

	const rows = data?.data ?? [];

	return (
		<>
			<PageHeader
				title="Standings"
				subtitle="Points come from the first correct answer to each problem. Equal scores share a rank."
				action={
					<TextField
						select
						size="small"
						label="Country"
						value={country}
						onChange={(e) => {
							setCountry(e.target.value);
							setPage(0);
						}}
						sx={{ minWidth: 220 }}
					>
						<MenuItem value="">Everyone</MenuItem>
						{countries.map((code) => (
							<MenuItem key={code} value={code}>
								{countryFlag(code)} {countryName(code)}
							</MenuItem>
						))}
					</TextField>
				}
			/>

			{mine && (
				<Card sx={{ mb: 3 }}>
					<CardContent>
						<Stack direction={{ xs: 'column', sm: 'row' }} spacing={{ xs: 1, sm: 4 }}>
							<Typography>
								<strong>Your rank:</strong> #{mine.global_rank}
							</Typography>
							{mine.country_rank && (
								<Typography>
									<strong>In {countryName(mine.country)}:</strong> #{mine.country_rank}
								</Typography>
							)}
							{mine.establishment_rank && (
								<Typography>
									<strong>At {mine.establishment}:</strong> #{mine.establishment_rank}
								</Typography>
							)}
							<Typography>
								<strong>Points:</strong> {mine.total_score}
							</Typography>
						</Stack>
					</CardContent>
				</Card>
			)}

			<ErrorAlert error={error} fallback="Could not load the standings." />
			{isLoading ? (
				<Loading label="Loading standings…" />
			) : (
				<Paper variant="outlined">
					<TableContainer>
						<Table aria-label="Standings" sx={{ opacity: isFetching ? 0.6 : 1 }}>
							<TableHead>
								<TableRow>
									<TableCell width={72}>Rank</TableCell>
									<TableCell>User</TableCell>
									<TableCell>Country</TableCell>
									<TableCell>Establishment</TableCell>
									<TableCell align="right">Solved</TableCell>
									<TableCell align="right">Points</TableCell>
								</TableRow>
							</TableHead>
							<TableBody>
								{rows.length === 0 && (
									<TableRow>
										<TableCell colSpan={6}>
											<Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
												Nobody here yet.
											</Typography>
										</TableCell>
									</TableRow>
								)}
								{rows.map((row) => (
									<TableRow
										key={row.user_id}
										selected={row.username === me?.username}
										sx={{ '&.Mui-selected': { bgcolor: 'action.selected' } }}
									>
										<TableCell>
											<Rank rank={row.rank} />
										</TableCell>
										<TableCell>
											<Stack direction="row" spacing={1.5} alignItems="center">
												<Avatar
													src={row.profile_image_url || undefined}
													sx={{ width: 28, height: 28 }}
												>
													{row.username.charAt(0).toUpperCase()}
												</Avatar>
												<Link
													component={RouterLink}
													to={`/users/${row.username}`}
													underline="hover"
												>
													{row.display_name}
												</Link>
												{row.display_name !== row.username && (
													<Typography variant="body2" color="text.secondary">
														@{row.username}
													</Typography>
												)}
											</Stack>
										</TableCell>
										<TableCell>
											{row.country
												? `${countryFlag(row.country)} ${countryName(row.country)}`
												: '—'}
										</TableCell>
										<TableCell>{row.establishment || '—'}</TableCell>
										<TableCell align="right">{row.solved_problems}</TableCell>
										<TableCell align="right">
											<strong>{row.total_score}</strong>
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
						rowsPerPageOptions={[10, 20, 50, 100]}
					/>
				</Paper>
			)}
		</>
	);
}
