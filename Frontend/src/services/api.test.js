import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';

import { setupStore } from '../app/store';
import { signedIn } from '../test/render';
import { API, server } from '../test/server';

import { apiSlice } from './api';

const me = { id: 1, username: 'ada', total_score: 10 };

describe('baseQueryWithReauth', () => {
	it('sends the bearer token and unwraps single results', async () => {
		let auth;
		server.use(
			http.get(`${API}/users/me`, ({ request }) => {
				auth = request.headers.get('Authorization');
				return HttpResponse.json({ data: me });
			})
		);
		const store = setupStore(signedIn());

		const result = await store.dispatch(apiSlice.endpoints.getMe.initiate());

		expect(auth).toBe('Bearer access-1');
		expect(result.data).toEqual(me);
	});

	it('refreshes once on 401, retries, and stores the new tokens', async () => {
		let refreshCalls = 0;
		server.use(
			http.get(`${API}/users/me`, ({ request }) =>
				request.headers.get('Authorization') === 'Bearer access-2'
					? HttpResponse.json({ data: me })
					: HttpResponse.json({ status: 401 }, { status: 401 })
			),
			http.get(`${API}/rankings/me`, ({ request }) =>
				request.headers.get('Authorization') === 'Bearer access-2'
					? HttpResponse.json({ data: { global_rank: 1 } })
					: HttpResponse.json({ status: 401 }, { status: 401 })
			),
			http.post(`${API}/auth/refreshtoken`, async ({ request }) => {
				refreshCalls += 1;
				const body = await request.json();
				expect(body.refresh_token).toBe('refresh-1');
				return HttpResponse.json({ access_token: 'access-2', refresh_token: 'refresh-2' });
			})
		);
		const store = setupStore(signedIn());

		const [a, b] = await Promise.all([
			store.dispatch(apiSlice.endpoints.getMe.initiate()),
			store.dispatch(apiSlice.endpoints.getMyRanking.initiate()),
		]);

		expect(a.data).toEqual(me);
		expect(b.data).toEqual({ global_rank: 1 });
		expect(refreshCalls).toBe(1);
		expect(store.getState().auth.accessToken).toBe('access-2');
		expect(JSON.parse(localStorage.getItem('session')).refreshToken).toBe('refresh-2');
	});

	it('signs out when the refresh fails', async () => {
		server.use(
			http.get(`${API}/users/me`, () => HttpResponse.json({ status: 401 }, { status: 401 })),
			http.post(`${API}/auth/refreshtoken`, () =>
				HttpResponse.json({ status: 401, message: 'Refresh token was already used' }, { status: 401 })
			)
		);
		const store = setupStore(signedIn());

		await store.dispatch(apiSlice.endpoints.getMe.initiate());

		// The cache is reset along with the session, so no stale data from the old user stays around.
		expect(store.getState().api.queries).toEqual({});
		expect(store.getState().auth.user).toBeNull();
		expect(localStorage.getItem('session')).toBeNull();
	});

	it('does not try to refresh a failed sign-in', async () => {
		let refreshCalls = 0;
		server.use(
			http.post(`${API}/auth/signin`, () =>
				HttpResponse.json({ message: 'Invalid username or password' }, { status: 401 })
			),
			http.post(`${API}/auth/refreshtoken`, () => {
				refreshCalls += 1;
				return HttpResponse.json({}, { status: 401 });
			})
		);
		const store = setupStore();

		const result = await store.dispatch(apiSlice.endpoints.signin.initiate({ username: 'a', password: 'b' }));

		expect(result.error.data.message).toBe('Invalid username or password');
		expect(refreshCalls).toBe(0);
	});
});
