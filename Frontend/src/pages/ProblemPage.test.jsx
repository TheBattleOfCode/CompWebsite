import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';

import { renderWithProviders, signedIn } from '../test/render';
import { API, server } from '../test/server';

import ProblemPage from './ProblemPage';

const problem = {
	id: 3,
	title: 'Double it',
	description: 'Multiply **your input** by two. <script>window.hacked = true</script>',
	type: 'NUMBER_GEN',
	difficulty_level: 2,
	max_score: 50,
	created_by_username: 'mod',
	created_at: '2026-01-01T10:00:00',
	solved: false,
	solver_count: 4,
	can_edit: false,
};

function useProblemHandlers({ status = { problem_id: 3, solved: false, attempts: 0, best_score: 0 } } = {}) {
	let currentStatus = status;
	server.use(
		http.get(`${API}/problems/3`, () => HttpResponse.json({ data: problem })),
		http.get(`${API}/problems/3/input`, () =>
			HttpResponse.json({ data: { problem_id: 3, input: '21', created_at: '2026-01-02T10:00:00' } })
		),
		http.get(`${API}/problems/3/status`, () => HttpResponse.json({ data: currentStatus })),
		http.post(`${API}/problems/submit`, async ({ request }) => {
			const body = await request.json();
			const correct = body.answer.trim() === '42';
			if (correct) {
				currentStatus = { problem_id: 3, solved: true, attempts: 1, best_score: 50 };
			}
			return HttpResponse.json({
				data: {
					submission_id: 1,
					is_correct: correct,
					score: correct ? 50 : 0,
					already_solved: false,
					total_score: correct ? 50 : 0,
					message: correct ? 'Correct answer! +50 points.' : 'Incorrect answer. Try again.',
				},
			});
		})
	);
}

describe('ProblemPage', () => {
	it('shows the problem and the personal input, without running embedded HTML', async () => {
		useProblemHandlers();
		renderWithProviders(<ProblemPage />, {
			route: '/problems/3',
			path: '/problems/:id',
			preloadedState: signedIn(),
		});

		expect(await screen.findByRole('heading', { name: 'Double it' })).toBeInTheDocument();
		expect(screen.getByText('your input')).toBeInTheDocument();
		expect(document.querySelector('script')).toBeNull();
		expect(window.hacked).toBeUndefined();
		expect(within(await screen.findByLabelText('Your input')).getByText('21')).toBeInTheDocument();
		expect(screen.queryByRole('button', { name: /delete/i })).not.toBeInTheDocument();
	});

	it('grades answers and marks the problem solved', async () => {
		useProblemHandlers();
		renderWithProviders(<ProblemPage />, {
			route: '/problems/3',
			path: '/problems/:id',
			preloadedState: signedIn(),
		});
		const answer = await screen.findByLabelText('Answer');

		await userEvent.type(answer, '41');
		await userEvent.click(screen.getByRole('button', { name: 'Submit' }));
		expect(await screen.findByText('Incorrect answer. Try again.')).toBeInTheDocument();

		await userEvent.clear(answer);
		await userEvent.type(answer, '42');
		await userEvent.click(screen.getByRole('button', { name: 'Submit' }));
		expect(await screen.findByText('Correct answer! +50 points.')).toBeInTheDocument();
		expect(await screen.findByText('Solved')).toBeInTheDocument();
	});

	it('offers edit and delete to the author', async () => {
		useProblemHandlers();
		server.use(http.get(`${API}/problems/3`, () => HttpResponse.json({ data: { ...problem, can_edit: true } })));
		renderWithProviders(<ProblemPage />, {
			route: '/problems/3',
			path: '/problems/:id',
			preloadedState: signedIn(['ROLE_USER', 'ROLE_MODERATOR']),
		});

		expect(await screen.findByRole('button', { name: /delete/i })).toBeInTheDocument();
		expect(screen.getByRole('link', { name: /edit/i })).toHaveAttribute('href', '/problems/3/edit');
	});
});
