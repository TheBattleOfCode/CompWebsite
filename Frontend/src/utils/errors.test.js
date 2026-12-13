import { describe, expect, it } from 'vitest';

import { getErrorMessage, getFieldErrors } from './errors';

describe('getErrorMessage', () => {
	it('uses the API message', () => {
		expect(getErrorMessage({ status: 409, data: { message: 'Username is already taken' } })).toBe(
			'Username is already taken'
		);
	});

	it('joins field errors', () => {
		const error = { status: 400, data: { message: 'Validation failed', errors: { a: 'A bad.', b: 'B bad.' } } };
		expect(getErrorMessage(error)).toBe('A bad. B bad.');
		expect(getFieldErrors(error)).toEqual({ a: 'A bad.', b: 'B bad.' });
	});

	it('explains network failures', () => {
		expect(getErrorMessage({ status: 'FETCH_ERROR' })).toMatch(/cannot reach the server/i);
	});

	it('falls back for unknown shapes', () => {
		expect(getErrorMessage({ status: 500, data: 'oops' }, 'Fallback')).toBe('Fallback');
		expect(getErrorMessage(null)).toBeNull();
	});
});
