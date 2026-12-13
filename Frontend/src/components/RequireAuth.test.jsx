import { screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';

import { renderWithProviders, signedIn } from '../test/render';

import RequireAuth from './RequireAuth';

const routes = [
	{ path: '/login', element: <p>Login page</p> },
	{ path: '/problems', element: <p>Problems page</p> },
];

describe('RequireAuth', () => {
	it('sends signed-out visitors to the sign-in page', () => {
		renderWithProviders(
			<RequireAuth>
				<p>Secret</p>
			</RequireAuth>,
			{ route: '/standings', path: '/standings', extraRoutes: routes }
		);
		expect(screen.getByText('Login page')).toBeInTheDocument();
		expect(screen.queryByText('Secret')).not.toBeInTheDocument();
	});

	it('shows the page to signed-in users', () => {
		renderWithProviders(
			<RequireAuth>
				<p>Secret</p>
			</RequireAuth>,
			{ route: '/standings', path: '/standings', extraRoutes: routes, preloadedState: signedIn() }
		);
		expect(screen.getByText('Secret')).toBeInTheDocument();
	});

	it('keeps users without the role out', () => {
		renderWithProviders(
			<RequireAuth roles={['ROLE_ADMIN']}>
				<p>Admin</p>
			</RequireAuth>,
			{ route: '/admin', path: '/admin', extraRoutes: routes, preloadedState: signedIn(['ROLE_USER']) }
		);
		expect(screen.getByText('Problems page')).toBeInTheDocument();
	});
});
