import { Add, CheckCircle, RadioButtonUnchecked } from '@mui/icons-material';
import {
	Button,
	Chip,
	FormControlLabel,
	MenuItem,
	Paper,
	Stack,
	Switch,
	Table,
	TableBody,
	TableCell,
	TableContainer,
	TableHead,
	TablePagination,
	TableRow,
	TextField,
	Tooltip,
	Typography,
} from '@mui/material';
import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { Link as RouterLink, useNavigate } from 'react-router-dom';

import { DifficultyChip, ErrorAlert, Loading, PageHeader } from '../components/common';
import { selectIsModerator } from '../features/auth/authSlice';
import { useGetMeQuery, useGetProblemsQuery } from '../services/api';
import { PROBLEM_TYPES, problemTypeLabel } from '../utils/problems';

const SORTS = [
	{ value: 'id:asc', label: 'Oldest first' },
	{ value: 'created_at:desc', label: 'Newest first' },
	{ value: 'difficulty_level:asc', label: 'Easiest first' },
	{ value: 'difficulty_level:desc', label: 'Hardest first' },
	{ value: 'max_score:desc', label: 'Most points' },
	{ value: 'title:asc', label: 'Title' },
];

/** Waits until typing pauses before searching. */
function useDebounced(value, delay = 300) {
	const [debounced, setDebounced] = useState(value);
	useEffect(() => {
		const timer = setTimeout(() => setDebounced(value), delay);
		return () => clearTimeout(timer);
	}, [value, delay]);
	return debounced;
}

export default function ProblemsPage() {
	const navigate = useNavigate();
	const isModerator = useSelector(selectIsModerator);
	const [search, setSearch] = useState('');
	const [type, setType] = useState('');
	const [difficulty, setDifficulty] = useState('');
	const [sort, setSort] = useState('id:asc');
	const [mine, setMine] = useState(false);
	const [page, setPage] = useState(0);
	const [size, setSize] = useState(20);
	const debouncedSearch = useDebounced(search);

	const [sortBy, sortDir] = sort.split(':');
	const { data, error, isLoading, isFetching } = useGetProblemsQuery({
		search: debouncedSearch.trim(),
		type,
		difficulty,
		mine: mine || undefined,
		sortBy,
		sortDir,
		page,
		size,
	});
	const { data: me } = useGetMeQuery();

	const resetPage = (setter) => (event) => {
		setter(event.target.value);
		setPage(0);
	};

	const problems = data?.data ?? [];

	return (
		<>
			<PageHeader
				title="Problems"
				subtitle={
					me
						? `${me.solved_problems} solved · ${me.total_score} points · rank #${me.global_rank}`
						: 'Pick a problem, get your personal input, submit the answer.'
				}
				action={
					isModerator && (
						<Button variant="contained" startIcon={<Add />} component={RouterLink} to="/problems/new">
							New problem
						</Button>
					)
				}
			/>

			<Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ mb: 2 }} alignItems={{ md: 'center' }}>
				<TextField
					label="Search titles"
					value={search}
					onChange={resetPage(setSearch)}
					size="small"
					sx={{ minWidth: 220 }}
				/>
				<TextField
					select
					label="Type"
					value={type}
					onChange={resetPage(setType)}
					size="small"
					sx={{ minWidth: 180 }}
				>
					<MenuItem value="">All types</MenuItem>
					{PROBLEM_TYPES.map((t) => (
						<MenuItem key={t.value} value={t.value}>
							{t.label}
						</MenuItem>
					))}
				</TextField>
				<TextField
					select
					label="Difficulty"
					value={difficulty}
					onChange={resetPage(setDifficulty)}
					size="small"
					sx={{ minWidth: 140 }}
				>
					<MenuItem value="">Any</MenuItem>
					{Array.from({ length: 10 }, (_, i) => i + 1).map((level) => (
						<MenuItem key={level} value={level}>
							{level}
						</MenuItem>
					))}
				</TextField>
				<TextField
					select
					label="Sort"
					value={sort}
					onChange={resetPage(setSort)}
					size="small"
					sx={{ minWidth: 170 }}
				>
					{SORTS.map((s) => (
						<MenuItem key={s.value} value={s.value}>
							{s.label}
						</MenuItem>
					))}
				</TextField>
				{isModerator && (
					<FormControlLabel
						control={
							<Switch
								checked={mine}
								onChange={(e) => {
									setMine(e.target.checked);
									setPage(0);
								}}
							/>
						}
						label="My problems"
					/>
				)}
			</Stack>

			<ErrorAlert error={error} fallback="Could not load problems." />
			{isLoading ? (
				<Loading label="Loading problems…" />
			) : (
				<Paper variant="outlined">
					<TableContainer>
						<Table aria-label="Problems" sx={{ opacity: isFetching ? 0.6 : 1 }}>
							<TableHead>
								<TableRow>
									<TableCell width={48} />
									<TableCell>Title</TableCell>
									<TableCell>Type</TableCell>
									<TableCell>Difficulty</TableCell>
									<TableCell align="right">Points</TableCell>
									<TableCell align="right">Solved by</TableCell>
								</TableRow>
							</TableHead>
							<TableBody>
								{problems.length === 0 && (
									<TableRow>
										<TableCell colSpan={6}>
											<Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
												No problems match these filters.
											</Typography>
										</TableCell>
									</TableRow>
								)}
								{problems.map((problem) => (
									<TableRow
										key={problem.id}
										hover
										sx={{ cursor: 'pointer' }}
										onClick={() => navigate(`/problems/${problem.id}`)}
									>
										<TableCell>
											{problem.solved ? (
												<Tooltip title="Solved">
													<CheckCircle color="success" fontSize="small" aria-label="Solved" />
												</Tooltip>
											) : (
												<RadioButtonUnchecked
													color="disabled"
													fontSize="small"
													aria-label="Not solved"
												/>
											)}
										</TableCell>
										<TableCell>
											<Typography
												component={RouterLink}
												to={`/problems/${problem.id}`}
												onClick={(e) => e.stopPropagation()}
												sx={{ fontWeight: 600, color: 'inherit', textDecoration: 'none' }}
											>
												{problem.title}
											</Typography>
										</TableCell>
										<TableCell>
											<Chip size="small" label={problemTypeLabel(problem.type)} />
										</TableCell>
										<TableCell>
											<DifficultyChip level={problem.difficulty_level} />
										</TableCell>
										<TableCell align="right">{problem.max_score}</TableCell>
										<TableCell align="right">{problem.solver_count ?? 0}</TableCell>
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
