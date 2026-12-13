const STORAGE_KEY = 'session';

/**
 * The signed-in session kept across reloads: the user and the token pair.
 * @returns {{ user: object, accessToken: string, refreshToken: string } | null}
 */
export function loadSession() {
	try {
		const raw = localStorage.getItem(STORAGE_KEY);
		if (!raw) {
			return null;
		}
		const session = JSON.parse(raw);
		if (!session?.accessToken || !session?.refreshToken || !session?.user?.username) {
			return null;
		}
		return session;
	} catch {
		return null;
	}
}

export function saveSession(session) {
	if (session) {
		localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
	} else {
		localStorage.removeItem(STORAGE_KEY);
	}
}
