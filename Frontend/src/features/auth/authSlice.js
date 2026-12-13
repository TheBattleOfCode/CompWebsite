import { createSlice } from '@reduxjs/toolkit';

import { loadSession, saveSession } from '../../services/session';

const initialState = loadSession() ?? { user: null, accessToken: null, refreshToken: null };

/** Turns the sign-in response into the session the app keeps. */
export function sessionFromSignin(response) {
	return {
		user: {
			id: response.id,
			username: response.username,
			email: response.email,
			roles: response.roles ?? [],
		},
		accessToken: response.access_token,
		refreshToken: response.refresh_token,
	};
}

const authSlice = createSlice({
	name: 'auth',
	initialState,
	reducers: {
		loggedIn: (state, { payload }) => {
			state.user = payload.user;
			state.accessToken = payload.accessToken;
			state.refreshToken = payload.refreshToken;
			saveSession(payload);
		},
		tokensRefreshed: (state, { payload }) => {
			state.accessToken = payload.accessToken;
			state.refreshToken = payload.refreshToken;
			saveSession({ user: state.user, accessToken: payload.accessToken, refreshToken: payload.refreshToken });
		},
		loggedOut: (state) => {
			state.user = null;
			state.accessToken = null;
			state.refreshToken = null;
			saveSession(null);
		},
	},
});

export const { loggedIn, tokensRefreshed, loggedOut } = authSlice.actions;

export const selectCurrentUser = (state) => state.auth.user;
export const selectAccessToken = (state) => state.auth.accessToken;
export const selectRoles = (state) => state.auth.user?.roles ?? [];
export const selectIsAdmin = (state) => selectRoles(state).includes('ROLE_ADMIN');
export const selectIsModerator = (state) =>
	selectRoles(state).some((role) => role === 'ROLE_MODERATOR' || role === 'ROLE_ADMIN');

export default authSlice.reducer;
