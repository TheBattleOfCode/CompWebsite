import {
	Chip,
	Link,
	Paper,
	Table,
	TableBody,
	TableCell,
	TableContainer,
	TableHead,
	TablePagination,
	TableRow,
	Typography,
} from '@mui/material';
import { useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';

import { ErrorAlert, Loading, PageHeader } from '../components/common';
import { useGetMySubmissionsQuery } from '../services/api';
import { formatDate } from '../utils/problems';

export default function SubmissionsPage() {
	const [page, setPage] = useState(0);
	const [size, setSize] = useState(20);
	const { data, error, isLoading } = useGetMySubmissionsQuery({ page, size });
	const rows = data?.data ?? [];

	return (
		<>
			<PageHeader title="My submissions" subtitle="Every answer you sent, newest first." />
			<ErrorAlert error={error} fallback="Could not load your submissions." />
			{isLoading ? (
				<Loading />
			) : (
				<Paper variant="outlined">
					<TableContainer>
						<Table aria-label="Submissions">
							<TableHead>
								<TableRow>
									<TableCell>When</TableCell>
									<TableCell>Problem</TableCell>
									<TableCell>Answer</TableCell>
									<TableCell>Result</TableCell>
									<TableCell align="right">Points</TableCell>
								</TableRow>
							</TableHead>
							<TableBody>
								{rows.length === 0 && (
									<TableRow>
										<TableCell colSpan={5}>
											<Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
												No submissions yet.{' '}
												<Link component={RouterLink} to="/problems">
													Pick a problem
												</Link>
												.
											</Typography>
										</TableCell>
									</TableRow>
								)}
								{rows.map((row) => (
									<TableRow key={row.id}>
										<TableCell sx={{ whiteSpace: 'nowrap' }}>
											{formatDate(row.submitted_at)}
										</TableCell>
										<TableCell>
											<Link
												component={RouterLink}
												to={`/problems/${row.problem_id}`}
												underline="hover"
											>
												{row.problem_title}
											</Link>
										</TableCell>
										<TableCell
											sx={{
												fontFamily: 'ui-monospace, Consolas, monospace',
												maxWidth: 260,
												overflow: 'hidden',
												textOverflow: 'ellipsis',
												whiteSpace: 'nowrap',
											}}
											title={row.submitted_answer}
										>
											{row.submitted_answer}
										</TableCell>
										<TableCell>
											<Chip
												size="small"
												color={row.is_correct ? 'success' : 'error'}
												label={row.is_correct ? 'Correct' : 'Wrong'}
											/>
										</TableCell>
										<TableCell align="right">{row.score > 0 ? `+${row.score}` : '0'}</TableCell>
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
