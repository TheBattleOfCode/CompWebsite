import { CssBaseline, ThemeProvider } from '@mui/material';
import { render } from '@testing-library/react';
import { Provider } from 'react-redux';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

import { setupStore } from '../app/store';
import { buildTheme } from '../theme';

export const signedIn = (roles = ['ROLE_USER']) => ({
	auth: {
		user: { id: 1, username: 'ada', email: 'ada@example.com', roles },
		accessToken: 'access-1',
		refreshToken: 'refresh-1',
	},
});

/**
 * Renders `ui` at `route` with a real store. `path` is the route pattern the element is mounted at;
 * `extraRoutes` adds other pages to navigate to.
 */
export function renderWithProviders(
	ui,
	{ route = '/', path = '*', preloadedState, extraRoutes = [], store = setupStore(preloadedState) } = {}
) {
	const result = render(
		<Provider store={store}>
			<ThemeProvider theme={buildTheme('light')}>
				<CssBaseline />
				<MemoryRouter initialEntries={[route]}>
					<Routes>
						<Route path={path} element={ui} />
						{extraRoutes.map(({ path: extraPath, element }) => (
							<Route key={extraPath} path={extraPath} element={element} />
						))}
					</Routes>
				</MemoryRouter>
			</ThemeProvider>
		</Provider>
	);
	return { store, ...result };
}
