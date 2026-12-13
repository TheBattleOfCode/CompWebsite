import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterAll, afterEach, beforeAll, vi } from 'vitest';

import { server } from './test/server';

// Node's fetch needs absolute URLs; the app uses a relative /api in the browser.
vi.stubEnv('VITE_API_URL', 'http://localhost/api');

// Recent Node versions define their own global localStorage, which is unusable without a flag and hides
// jsdom's. Use a simple in-memory one when that happens.
if (typeof globalThis.localStorage?.clear !== 'function') {
	const items = new Map();
	const memoryStorage = {
		getItem: (key) => (items.has(key) ? items.get(key) : null),
		setItem: (key, value) => items.set(key, String(value)),
		removeItem: (key) => items.delete(key),
		clear: () => items.clear(),
		key: (index) => [...items.keys()][index] ?? null,
		get length() {
			return items.size;
		},
	};
	Object.defineProperty(globalThis, 'localStorage', { value: memoryStorage, configurable: true });
}

// jsdom's AbortSignal is not the one Node's fetch accepts; drop the signal in tests (nothing here aborts).
const NodeRequest = globalThis.Request;
globalThis.Request = class extends NodeRequest {
	constructor(input, init = {}) {
		const { signal: _signal, ...rest } = init;
		super(input, rest);
	}
};

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }));
afterEach(() => {
	server.resetHandlers();
	cleanup();
	localStorage.clear();
});
afterAll(() => server.close());
