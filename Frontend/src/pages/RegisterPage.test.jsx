import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';

import { renderWithProviders } from '../test/render';
import { API, server } from '../test/server';
import { validateRegistration } from '../utils/validation';

import RegisterPage from './RegisterPage';

describe('validateRegistration', () => {
	it('accepts a valid form', () => {
		expect(
			validateRegistration({
				username: 'ada_l',
				email: 'ada@example.com',
				password: 'secret1',
				confirm: 'secret1',
			})
		).toEqual({});
	});

	it('flags each invalid field', () => {
		const errors = validateRegistration({ username: 'a b', email: 'nope', password: '123', confirm: '1234' });
		expect(Object.keys(errors).sort()).toEqual(['confirm', 'email', 'password', 'username']);
	});
});

describe('RegisterPage', () => {
	it('keeps the username as typed and shows conflicts from the API', async () => {
		let sent;
		server.use(
			http.post(`${API}/auth/signup`, async ({ request }) => {
				sent = await request.json();
				return HttpResponse.json({ status: 409, message: 'Username is already taken' }, { status: 409 });
			})
		);
		renderWithProviders(<RegisterPage />, { route: '/register', path: '/register' });

		await userEvent.type(screen.getByLabelText(/^username/i), 'AdaLove');
		await userEvent.type(screen.getByLabelText(/^email/i), 'ada@example.com');
		await userEvent.type(screen.getByLabelText(/^password/i), 'secret1');
		await userEvent.type(screen.getByLabelText(/^confirm password/i), 'secret1');
		await userEvent.click(screen.getByRole('button', { name: /create account/i }));

		expect(await screen.findByText('Username is already taken')).toBeInTheDocument();
		expect(sent).toEqual({ username: 'AdaLove', email: 'ada@example.com', password: 'secret1' });
	});
});
