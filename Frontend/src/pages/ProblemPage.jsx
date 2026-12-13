import { CheckCircle, ContentCopy, Delete, Download, Edit } from '@mui/icons-material';
import {
	Alert,
	Box,
	Button,
	Card,
	CardContent,
	Chip,
	Dialog,
	DialogActions,
	DialogContent,
	DialogContentText,
	DialogTitle,
	Grid,
	IconButton,
	Stack,
	TextField,
	Tooltip,
	Typography,
} from '@mui/material';
import { useState } from 'react';
import { Link as RouterLink, useNavigate, useParams } from 'react-router-dom';

import { CodeBlock, DifficultyChip, ErrorAlert, Loading, Markdown } from '../components/common';
import {
	useDeleteProblemMutation,
	useGetProblemInputQuery,
	useGetProblemQuery,
	useGetProblemStatusQuery,
	useSubmitAnswerMutation,
} from '../services/api';
import { getErrorMessage } from '../utils/errors';
import { formatDate, problemTypeLabel } from '../utils/problems';

function downloadText(filename, text) {
	const url = URL.createObjectURL(new Blob([text], { type: 'text/plain' }));
	const link = document.createElement('a');
	link.href = url;
	link.download = filename;
	link.click();
	URL.revokeObjectURL(url);
}

function YourInput({ problemId }) {
	const { data, error, isLoading } = useGetProblemInputQuery(problemId);
	const [copied, setCopied] = useState(false);

	const copy = async () => {
		try {
			await navigator.clipboard.writeText(data.input);
			setCopied(true);
			setTimeout(() => setCopied(false), 1500);
		} catch {
			setCopied(false);
		}
	};

	return (
		<Card>
			<CardContent>
				<Stack direction="row" alignItems="center" justifyContent="space-between" sx={{ mb: 1 }}>
					<Typography variant="h6" component="h2">
						Your input
					</Typography>
					{data && data.input !== '' && (
						<Stack direction="row">
							<Tooltip title={copied ? 'Copied' : 'Copy'}>
								<IconButton aria-label="Copy input" onClick={copy}>
									<ContentCopy fontSize="small" />
								</IconButton>
							</Tooltip>
							<Tooltip title="Download">
								<IconButton
									aria-label="Download input"
									onClick={() => downloadText(`problem-${problemId}-input.txt`, data.input)}
								>
									<Download fontSize="small" />
								</IconButton>
							</Tooltip>
						</Stack>
					)}
				</Stack>
				<Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
					This input is yours alone and stays the same, so work on it at your own pace.
				</Typography>
				{isLoading && <Loading label="Generating your input…" />}
				<ErrorAlert error={error} fallback="Could not get your input." />
				{data &&
					(data.input === '' ? (
						<Typography color="text.secondary">
							This problem has no input: answer from the description.
						</Typography>
					) : (
						<CodeBlock label="Your input">{data.input}</CodeBlock>
					))}
			</CardContent>
		</Card>
	);
}

function SubmitAnswer({ problemId }) {
	const [answer, setAnswer] = useState('');
	const [submit, { data: result, error, isLoading, reset }] = useSubmitAnswerMutation();
	const { data: status } = useGetProblemStatusQuery(problemId);

	const handleSubmit = async (event) => {
		event.preventDefault();
		try {
			const response = await submit({ problemId, answer }).unwrap();
			if (response.is_correct) {
				setAnswer('');
			}
		} catch {
			// Shown from the mutation state.
		}
	};

	return (
		<Card>
			<CardContent>
				<Stack direction="row" alignItems="center" justifyContent="space-between" sx={{ mb: 1 }}>
					<Typography variant="h6" component="h2">
						Your answer
					</Typography>
					{status?.solved && <Chip color="success" icon={<CheckCircle />} label="Solved" />}
				</Stack>
				{status && (
					<Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
						{status.attempts} {status.attempts === 1 ? 'attempt' : 'attempts'}
						{status.solved ? ` · ${status.best_score} points earned` : ''}
					</Typography>
				)}
				<Stack component="form" spacing={2} onSubmit={handleSubmit}>
					<TextField
						label="Answer"
						value={answer}
						onChange={(e) => {
							setAnswer(e.target.value);
							if (result || error) {
								reset();
							}
						}}
						multiline
						minRows={2}
						maxRows={10}
						inputProps={{ style: { fontFamily: 'ui-monospace, Consolas, monospace' } }}
					/>
					<Button type="submit" variant="contained" disabled={isLoading || !answer.trim()}>
						{isLoading ? 'Checking…' : 'Submit'}
					</Button>
				</Stack>
				{result && (
					<Alert severity={result.is_correct ? 'success' : 'error'} sx={{ mt: 2 }} role="status">
						{result.message}
					</Alert>
				)}
				{error && (
					<Alert severity="error" sx={{ mt: 2 }}>
						{getErrorMessage(error)}
					</Alert>
				)}
			</CardContent>
		</Card>
	);
}

export default function ProblemPage() {
	const { id } = useParams();
	const problemId = Number(id);
	const navigate = useNavigate();
	const { data: problem, error, isLoading } = useGetProblemQuery(problemId, { skip: !Number.isInteger(problemId) });
	const [deleteProblem, { isLoading: deleting, error: deleteError }] = useDeleteProblemMutation();
	const [confirmOpen, setConfirmOpen] = useState(false);

	if (!Number.isInteger(problemId)) {
		return <Alert severity="error">This problem link is not valid.</Alert>;
	}
	if (isLoading) {
		return <Loading label="Loading problem…" />;
	}
	if (error) {
		return <ErrorAlert error={error} fallback="Could not load this problem." />;
	}

	const handleDelete = async () => {
		try {
			await deleteProblem(problemId).unwrap();
			navigate('/problems', { replace: true });
		} catch {
			setConfirmOpen(false);
		}
	};

	return (
		<>
			<Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={2} sx={{ mb: 3 }}>
				<Box>
					<Typography variant="h4" component="h1" gutterBottom>
						{problem.title}
					</Typography>
					<Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap>
						<Chip size="small" label={problemTypeLabel(problem.type)} />
						<DifficultyChip level={problem.difficulty_level} />
						<Chip size="small" variant="outlined" label={`${problem.max_score} points`} />
						<Chip size="small" variant="outlined" label={`Solved by ${problem.solver_count ?? 0}`} />
					</Stack>
					<Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
						By {problem.created_by_username} · {formatDate(problem.created_at)}
					</Typography>
				</Box>
				{problem.can_edit && (
					<Stack direction="row" spacing={1} alignItems="flex-start">
						<Button startIcon={<Edit />} component={RouterLink} to={`/problems/${problemId}/edit`}>
							Edit
						</Button>
						<Button color="error" startIcon={<Delete />} onClick={() => setConfirmOpen(true)}>
							Delete
						</Button>
					</Stack>
				)}
			</Stack>
			<ErrorAlert error={deleteError} fallback="Could not delete this problem." />

			<Grid container spacing={3}>
				<Grid item xs={12} md={7}>
					<Card>
						<CardContent>
							<Markdown source={problem.description} />
							{(problem.sample_input || problem.sample_output) && (
								<Grid container spacing={2} sx={{ mt: 1 }}>
									{problem.sample_input && (
										<Grid item xs={12} sm={6}>
											<Typography variant="subtitle2" gutterBottom>
												Sample input
											</Typography>
											<CodeBlock label="Sample input">{problem.sample_input}</CodeBlock>
										</Grid>
									)}
									{problem.sample_output && (
										<Grid item xs={12} sm={6}>
											<Typography variant="subtitle2" gutterBottom>
												Sample output
											</Typography>
											<CodeBlock label="Sample output">{problem.sample_output}</CodeBlock>
										</Grid>
									)}
								</Grid>
							)}
						</CardContent>
					</Card>
				</Grid>
				<Grid item xs={12} md={5}>
					<Stack spacing={3}>
						<YourInput key={`in-${problemId}`} problemId={problemId} />
						<SubmitAnswer key={`ans-${problemId}`} problemId={problemId} />
					</Stack>
				</Grid>
			</Grid>

			<Dialog open={confirmOpen} onClose={() => setConfirmOpen(false)}>
				<DialogTitle>Delete “{problem.title}”?</DialogTitle>
				<DialogContent>
					<DialogContentText>
						Every submission for this problem is deleted too, and solvers lose the points they earned from
						it. This cannot be undone.
					</DialogContentText>
				</DialogContent>
				<DialogActions>
					<Button onClick={() => setConfirmOpen(false)}>Cancel</Button>
					<Button color="error" variant="contained" onClick={handleDelete} disabled={deleting}>
						{deleting ? 'Deleting…' : 'Delete'}
					</Button>
				</DialogActions>
			</Dialog>
		</>
	);
}
