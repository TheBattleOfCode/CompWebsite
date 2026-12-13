import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react';

import { loggedOut, tokensRefreshed } from '../features/auth/authSlice';

/** In development Vite proxies /api to the backend (see vite.config.js); set VITE_API_URL to point elsewhere. */
export const API_URL = import.meta.env.VITE_API_URL || '/api';

const rawBaseQuery = fetchBaseQuery({
	baseUrl: API_URL,
	prepareHeaders: (headers, { getState }) => {
		const token = getState().auth.accessToken;
		if (token) {
			headers.set('Authorization', `Bearer ${token}`);
		}
		return headers;
	},
});

const PUBLIC_AUTH_PATHS = ['/auth/signin', '/auth/signup', '/auth/refreshtoken'];

function isPublicAuthCall(args) {
	const url = typeof args === 'string' ? args : args.url;
	return PUBLIC_AUTH_PATHS.includes(url);
}

/** The refresh in flight, shared by every request that hit a 401 meanwhile: a refresh token works only once. */
let refreshInFlight = null;

async function refreshSession(api, extraOptions) {
	const refreshToken = api.getState().auth.refreshToken;
	if (!refreshToken) {
		return false;
	}
	const result = await rawBaseQuery(
		{ url: '/auth/refreshtoken', method: 'POST', body: { refresh_token: refreshToken } },
		api,
		extraOptions
	);
	if (result.data?.access_token) {
		api.dispatch(
			tokensRefreshed({ accessToken: result.data.access_token, refreshToken: result.data.refresh_token })
		);
		return true;
	}
	return false;
}

/**
 * Sends the request with the access token. On a 401 it refreshes the session once and retries; if the
 * refresh fails, the user is signed out and every cached query is dropped.
 */
export const baseQueryWithReauth = async (args, api, extraOptions) => {
	const tokenUsed = api.getState().auth.accessToken;
	let result = await rawBaseQuery(args, api, extraOptions);
	if (result.error?.status !== 401 || !tokenUsed || isPublicAuthCall(args)) {
		return result;
	}

	let refreshed;
	if (api.getState().auth.accessToken !== tokenUsed) {
		// Another request already refreshed the session while this one was in flight.
		refreshed = Boolean(api.getState().auth.accessToken);
	} else {
		refreshInFlight ??= refreshSession(api, extraOptions).finally(() => {
			refreshInFlight = null;
		});
		refreshed = await refreshInFlight;
	}

	if (refreshed) {
		result = await rawBaseQuery(args, api, extraOptions);
	} else {
		api.dispatch(loggedOut());
		api.dispatch(apiSlice.util.resetApiState());
	}
	return result;
};

const unwrapData = (response) => response.data;

/** Page responses keep their shape: { data, total_count, meta }. */
const pageQuery =
	(url) =>
	(params = {}) => ({
		url,
		params: Object.fromEntries(
			Object.entries(params).filter(([, value]) => value !== undefined && value !== null && value !== '')
		),
	});

export const apiSlice = createApi({
	reducerPath: 'api',
	baseQuery: baseQueryWithReauth,
	tagTypes: ['Problem', 'Status', 'Me', 'Ranking', 'Submission', 'AdminUser', 'Stats'],
	endpoints: (builder) => ({
		// ---------------------------------------------------------------- auth
		signin: builder.mutation({
			query: (credentials) => ({ url: '/auth/signin', method: 'POST', body: credentials }),
		}),
		signup: builder.mutation({
			query: (account) => ({ url: '/auth/signup', method: 'POST', body: account }),
		}),
		logout: builder.mutation({
			query: () => ({ url: '/auth/logout', method: 'POST' }),
		}),

		// ---------------------------------------------------------------- problems
		getProblems: builder.query({
			query: pageQuery('/problems'),
			providesTags: (result) => [
				{ type: 'Problem', id: 'LIST' },
				...(result?.data ?? []).map((problem) => ({ type: 'Problem', id: problem.id })),
			],
		}),
		getProblem: builder.query({
			query: (id) => `/problems/${id}`,
			transformResponse: unwrapData,
			providesTags: (result, error, id) => [{ type: 'Problem', id }],
		}),
		getProblemInput: builder.query({
			query: (id) => `/problems/${id}/input`,
			transformResponse: unwrapData,
			providesTags: (result, error, id) => [{ type: 'Problem', id: `input-${id}` }],
		}),
		getProblemStatus: builder.query({
			query: (id) => `/problems/${id}/status`,
			transformResponse: unwrapData,
			providesTags: (result, error, id) => [{ type: 'Status', id }],
		}),
		submitAnswer: builder.mutation({
			query: ({ problemId, answer }) => ({
				url: '/problems/submit',
				method: 'POST',
				body: { problem_id: problemId, answer },
			}),
			transformResponse: unwrapData,
			invalidatesTags: (result, error, { problemId }) => [
				{ type: 'Status', id: problemId },
				{ type: 'Problem', id: problemId },
				{ type: 'Problem', id: 'LIST' },
				'Me',
				'Ranking',
				'Submission',
			],
		}),
		createProblem: builder.mutation({
			query: (problem) => ({ url: '/problems', method: 'POST', body: problem }),
			transformResponse: unwrapData,
			invalidatesTags: [{ type: 'Problem', id: 'LIST' }, 'Stats'],
		}),
		updateProblem: builder.mutation({
			query: ({ id, ...problem }) => ({ url: `/problems/${id}`, method: 'PUT', body: problem }),
			transformResponse: unwrapData,
			invalidatesTags: (result, error, { id }) => [
				{ type: 'Problem', id },
				{ type: 'Problem', id: `input-${id}` },
				{ type: 'Problem', id: 'LIST' },
			],
		}),
		deleteProblem: builder.mutation({
			query: (id) => ({ url: `/problems/${id}`, method: 'DELETE' }),
			invalidatesTags: [{ type: 'Problem', id: 'LIST' }, 'Me', 'Ranking', 'Submission', 'Stats'],
		}),
		previewGenerators: builder.mutation({
			query: (code) => ({ url: '/problems/preview', method: 'POST', body: code }),
			transformResponse: unwrapData,
		}),
		getMySubmissions: builder.query({
			query: pageQuery('/problems/submissions'),
			providesTags: ['Submission'],
		}),

		// ---------------------------------------------------------------- rankings
		getRankings: builder.query({
			query: pageQuery('/rankings'),
			providesTags: ['Ranking'],
		}),
		getMyRanking: builder.query({
			query: () => '/rankings/me',
			transformResponse: unwrapData,
			providesTags: ['Ranking'],
		}),
		getRankingCountries: builder.query({
			query: () => '/rankings/countries',
			transformResponse: unwrapData,
			providesTags: ['Ranking'],
		}),

		// ---------------------------------------------------------------- users
		getMe: builder.query({
			query: () => '/users/me',
			transformResponse: unwrapData,
			providesTags: ['Me'],
		}),
		updateMe: builder.mutation({
			query: (profile) => ({ url: '/users/me', method: 'PUT', body: profile }),
			transformResponse: unwrapData,
			invalidatesTags: ['Me', 'Ranking'],
		}),
		changePassword: builder.mutation({
			query: (passwords) => ({ url: '/users/me/password', method: 'PUT', body: passwords }),
		}),
		getUserProfile: builder.query({
			query: (username) => `/users/${encodeURIComponent(username)}`,
			transformResponse: unwrapData,
			providesTags: ['Ranking'],
		}),

		// ---------------------------------------------------------------- admin
		getAdminStats: builder.query({
			query: () => '/admin/stats',
			transformResponse: unwrapData,
			providesTags: ['Stats'],
		}),
		getAdminUsers: builder.query({
			query: pageQuery('/admin/users'),
			providesTags: ['AdminUser'],
		}),
		updateUserRoles: builder.mutation({
			query: ({ id, roles }) => ({ url: `/admin/users/${id}/roles`, method: 'PUT', body: { roles } }),
			transformResponse: unwrapData,
			invalidatesTags: ['AdminUser', 'Stats'],
		}),
	}),
});

export const {
	useSigninMutation,
	useSignupMutation,
	useLogoutMutation,
	useGetProblemsQuery,
	useGetProblemQuery,
	useGetProblemInputQuery,
	useGetProblemStatusQuery,
	useSubmitAnswerMutation,
	useCreateProblemMutation,
	useUpdateProblemMutation,
	useDeleteProblemMutation,
	usePreviewGeneratorsMutation,
	useGetMySubmissionsQuery,
	useGetRankingsQuery,
	useGetMyRankingQuery,
	useGetRankingCountriesQuery,
	useGetMeQuery,
	useUpdateMeMutation,
	useChangePasswordMutation,
	useGetUserProfileQuery,
	useGetAdminStatsQuery,
	useGetAdminUsersQuery,
	useUpdateUserRolesMutation,
} = apiSlice;
