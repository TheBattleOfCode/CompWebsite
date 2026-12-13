import { PlayArrow } from '@mui/icons-material';
import {
	Alert,
	Button,
	Card,
	CardContent,
	Grid,
	MenuItem,
	Slider,
	Stack,
	Tab,
	Tabs,
	TextField,
	Typography,
} from '@mui/material';
import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';

import { CodeBlock, ErrorAlert, Loading, Markdown, PageHeader } from '../components/common';
import {
	useCreateProblemMutation,
	useGetProblemQuery,
	usePreviewGeneratorsMutation,
	useUpdateProblemMutation,
} from '../services/api';
import { getErrorMessage, getFieldErrors } from '../utils/errors';
import { PROBLEM_TYPES } from '../utils/problems';

const EXAMPLE_INPUT = `// Runs once per user. Return the input they will see.
function generateInput() {
  const numbers = [];
  for (let i = 0; i < 10; i++) {
    numbers.push(1 + Math.floor(Math.random() * 100));
  }
  return numbers.join(' ');
}`;

const EXAMPLE_OUTPUT = `// Receives the input generateInput returned. Return the expected answer.
function generateOutput(input) {
  return input.split(' ').map(Number).reduce((a, b) => a + b, 0);
}`;

const EMPTY = {
	title: '',
	description: 'Add up all the numbers in your input.\n\nAnswer with a single number.',
	type: 'NUMBER_GEN',
	difficulty_level: 3,
	max_score: 100,
	sample_input: '1 2 3',
	sample_output: '6',
	input_generator_code: EXAMPLE_INPUT,
	output_generator_code: EXAMPLE_OUTPUT,
};

function fromProblem(problem) {
	return {
		title: problem.title ?? '',
		description: problem.description ?? '',
		type: problem.type ?? 'NUMBER_GEN',
		difficulty_level: problem.difficulty_level ?? 3,
		max_score: problem.max_score ?? 100,
		sample_input: problem.sample_input ?? '',
		sample_output: problem.sample_output ?? '',
		input_generator_code: problem.input_generator_code ?? '',
		output_generator_code: problem.output_generator_code ?? '',
	};
}

const codeFieldProps = {
	multiline: true,
	minRows: 8,
	fullWidth: true,
	inputProps: { spellCheck: false, style: { fontFamily: 'ui-monospace, Consolas, monospace', fontSize: 14 } },
};

/** Keyed by the route id, so moving between problems (or to a new one) starts from a fresh form. */
export default function ProblemEditorPage() {
	const { id } = useParams();
	return <ProblemEditor key={id ?? 'new'} id={id} />;
}

function ProblemEditor({ id }) {
	const editing = id !== undefined;
	const problemId = Number(id);
	const navigate = useNavigate();

	const { data: existing, error: loadError, isLoading } = useGetProblemQuery(problemId, { skip: !editing });
	const [createProblem, createState] = useCreateProblemMutation();
	const [updateProblem, updateState] = useUpdateProblemMutation();
	const [preview, previewState] = usePreviewGeneratorsMutation();
	const [form, setForm] = useState(editing ? null : EMPTY);
	const [descriptionTab, setDescriptionTab] = useState('write');

	useEffect(() => {
		if (editing && existing && form === null) {
			setForm(fromProblem(existing));
		}
	}, [editing, existing, form]);

	if (editing && isLoading) {
		return <Loading label="Loading problem…" />;
	}
	if (loadError) {
		return <ErrorAlert error={loadError} fallback="Could not load this problem." />;
	}
	if (editing && existing && !existing.can_edit) {
		return <Alert severity="warning">Only this problem’s author or an admin can edit it.</Alert>;
	}
	if (!form) {
		return <Loading />;
	}

	const saveState = editing ? updateState : createState;
	const fieldErrors = getFieldErrors(saveState.error);
	const set = (field) => (event) => setForm({ ...form, [field]: event.target.value });

	const handleSave = async (event) => {
		event.preventDefault();
		const body = {
			...form,
			title: form.title.trim(),
			max_score: Number(form.max_score),
			difficulty_level: Number(form.difficulty_level),
		};
		try {
			const saved = editing
				? await updateProblem({ id: problemId, ...body }).unwrap()
				: await createProblem(body).unwrap();
			navigate(`/problems/${saved.id}`);
		} catch {
			// Shown below.
		}
	};

	const runPreview = () =>
		preview({
			input_generator_code: form.input_generator_code,
			output_generator_code: form.output_generator_code,
		});

	return (
		<>
			<PageHeader
				title={editing ? 'Edit problem' : 'New problem'}
				subtitle={
					editing
						? 'Changing a generator gives every user a fresh input. Earned points are kept.'
						: 'Each user gets their own input from your generators, so answers cannot be shared.'
				}
			/>
			<Grid container spacing={3} component="form" onSubmit={handleSave} noValidate>
				<Grid item xs={12} md={6}>
					<Card>
						<CardContent>
							<Stack spacing={2}>
								<TextField
									label="Title"
									value={form.title}
									onChange={set('title')}
									required
									error={Boolean(fieldErrors.title)}
									helperText={fieldErrors.title}
									inputProps={{ maxLength: 255 }}
								/>
								<Stack direction="row" spacing={2}>
									<TextField
										select
										label="Type"
										value={form.type}
										onChange={set('type')}
										sx={{ flex: 1 }}
									>
										{PROBLEM_TYPES.map((t) => (
											<MenuItem key={t.value} value={t.value}>
												{t.label}
											</MenuItem>
										))}
									</TextField>
									<TextField
										label="Points"
										type="number"
										value={form.max_score}
										onChange={set('max_score')}
										inputProps={{ min: 1, max: 10000 }}
										error={Boolean(fieldErrors.maxScore || fieldErrors.max_score)}
										helperText={fieldErrors.maxScore || fieldErrors.max_score}
										sx={{ width: 140 }}
									/>
								</Stack>
								<div>
									<Typography id="difficulty-label" gutterBottom>
										Difficulty: {form.difficulty_level}/10
									</Typography>
									<Slider
										aria-labelledby="difficulty-label"
										value={Number(form.difficulty_level)}
										min={1}
										max={10}
										step={1}
										marks
										onChange={(e, value) => setForm({ ...form, difficulty_level: value })}
									/>
								</div>
								<Tabs value={descriptionTab} onChange={(e, tab) => setDescriptionTab(tab)}>
									<Tab value="write" label="Description" />
									<Tab value="preview" label="Preview" />
								</Tabs>
								{descriptionTab === 'write' ? (
									<TextField
										label="Description (Markdown)"
										value={form.description}
										onChange={set('description')}
										multiline
										minRows={8}
										required
										error={Boolean(fieldErrors.description)}
										helperText={fieldErrors.description}
									/>
								) : (
									<Markdown source={form.description} />
								)}
								<Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
									<TextField
										label="Sample input"
										value={form.sample_input}
										onChange={set('sample_input')}
										multiline
										minRows={2}
										fullWidth
									/>
									<TextField
										label="Sample output"
										value={form.sample_output}
										onChange={set('sample_output')}
										multiline
										minRows={2}
										fullWidth
									/>
								</Stack>
							</Stack>
						</CardContent>
					</Card>
				</Grid>

				<Grid item xs={12} md={6}>
					<Card>
						<CardContent>
							<Stack spacing={2}>
								<Typography variant="h6" component="h2">
									Generators
								</Typography>
								<Typography variant="body2" color="text.secondary">
									JavaScript, run in a sandbox with a time limit and no access to the network or
									files. Define <code>generateInput()</code> and <code>generateOutput(input)</code>,
									or write an expression whose value is the result (the input is then in{' '}
									<code>input</code>). The input generator is optional.
								</Typography>
								<TextField
									label="Input generator"
									value={form.input_generator_code}
									onChange={set('input_generator_code')}
									{...codeFieldProps}
								/>
								<TextField
									label="Output generator"
									value={form.output_generator_code}
									onChange={set('output_generator_code')}
									required
									error={Boolean(
										fieldErrors.outputGeneratorCode || fieldErrors.output_generator_code
									)}
									helperText={fieldErrors.outputGeneratorCode || fieldErrors.output_generator_code}
									{...codeFieldProps}
								/>
								<Button
									variant="outlined"
									startIcon={<PlayArrow />}
									onClick={runPreview}
									disabled={previewState.isLoading || !form.output_generator_code.trim()}
								>
									{previewState.isLoading ? 'Running…' : 'Try the generators'}
								</Button>
								{previewState.error && (
									<Alert severity="error">{getErrorMessage(previewState.error)}</Alert>
								)}
								{previewState.data && !previewState.error && (
									<Grid container spacing={2}>
										<Grid item xs={12} sm={6}>
											<Typography variant="subtitle2" gutterBottom>
												Generated input
											</Typography>
											<CodeBlock label="Generated input">
												{previewState.data.input || '(empty)'}
											</CodeBlock>
										</Grid>
										<Grid item xs={12} sm={6}>
											<Typography variant="subtitle2" gutterBottom>
												Expected answer
											</Typography>
											<CodeBlock label="Expected answer">{previewState.data.output}</CodeBlock>
										</Grid>
									</Grid>
								)}
							</Stack>
						</CardContent>
					</Card>
				</Grid>

				<Grid item xs={12}>
					{saveState.error && <Alert severity="error">{getErrorMessage(saveState.error)}</Alert>}
					<Stack direction="row" spacing={2} justifyContent="flex-end" sx={{ mt: 2 }}>
						<Button onClick={() => navigate(-1)}>Cancel</Button>
						<Button type="submit" variant="contained" disabled={saveState.isLoading || !form.title.trim()}>
							{saveState.isLoading ? 'Saving…' : editing ? 'Save changes' : 'Create problem'}
						</Button>
					</Stack>
				</Grid>
			</Grid>
		</>
	);
}
