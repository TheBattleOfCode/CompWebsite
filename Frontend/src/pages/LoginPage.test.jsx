import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';

import { renderWithProviders } from '../test/render';
import { API, server } from '../test/server';

import LoginPage from './LoginPage';

describe('LoginPage', () => {
	it('signs in, keeps the session and goes to the problems', async () => {
		server.use(
			http.post(`${API}/auth/signin`, async ({ request }) => {
				const body = await request.json();
				expect(body).toEqual({ username: 'ada', password: 'secret1' });
				return HttpResponse.json({
					access_token: 'a1',
					refresh_token: 'r1',
					token_type: 'Bearer',
					id: 7,
					username: 'ada',
					email: 'ada@example.com',
					roles: ['ROLE_USER'],
				});
			})
		);
		const { store } = renderWithProviders(<LoginPage />, {
			route: '/login',
			path: '/login',
			extraRoutes: [{ path: '/problems', element: <p>Problems page</p> }],
		});

		await userEvent.type(screen.getByLabelText(/username/i), ' ada ');
		await userEvent.type(screen.getByLabelText(/password/i), 'secret1');
		await userEvent.click(screen.getByRole('button', { name: /sign in/i }));

		expect(await screen.findByText('Problems page')).toBeInTheDocument();
		expect(store.getState().auth.user.username).toBe('ada');
		expect(JSON.parse(localStorage.getItem('session')).accessToken).toBe('a1');
	});

	it('shows the error from the API', async () => {
		server.use(
			http.post(`${API}/auth/signin`, () =>
				HttpResponse.json({ status: 401, message: 'Invalid username or password' }, { status: 401 })
			)
		);
		renderWithProviders(<LoginPage />, { route: '/login', path: '/login' });

		await userEvent.type(screen.getByLabelText(/username/i), 'ada');
		await userEvent.type(screen.getByLabelText(/password/i), 'nope');
		await userEvent.click(screen.getByRole('button', { name: /sign in/i }));

		expect(await screen.findByText('Invalid username or password')).toBeInTheDocument();
	});
});
