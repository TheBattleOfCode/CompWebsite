/**
 * A readable message for a failed RTK Query call. The API answers with
 * { status, error, message, errors? }, where errors maps field names to messages.
 */
export function getErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
	if (!error) {
		return null;
	}
	if (error.status === 'FETCH_ERROR') {
		return 'Cannot reach the server. Check your connection and try again.';
	}
	const body = error.data;
	if (body && typeof body === 'object') {
		if (body.errors && typeof body.errors === 'object') {
			const details = Object.values(body.errors).filter(Boolean);
			if (details.length > 0) {
				return details.join(' ');
			}
		}
		if (typeof body.message === 'string' && body.message) {
			return body.message;
		}
	}
	return fallback;
}

/** Field name to message, for showing validation errors next to form fields. */
export function getFieldErrors(error) {
	const errors = error?.data?.errors;
	return errors && typeof errors === 'object' ? errors : {};
}
