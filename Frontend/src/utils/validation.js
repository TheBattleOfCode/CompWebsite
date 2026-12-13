const USERNAME_PATTERN = /^[A-Za-z0-9_.-]{3,20}$/;
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/** The same rules the API enforces, checked before sending. */
export function validateRegistration({ username, email, password, confirm }) {
	const errors = {};
	if (!USERNAME_PATTERN.test(username)) {
		errors.username = '3-20 characters: letters, digits, "_", "." or "-".';
	}
	if (!EMAIL_PATTERN.test(email) || email.length > 50) {
		errors.email = 'Enter a valid email address.';
	}
	if (password.length < 6 || password.length > 40) {
		errors.password = 'Between 6 and 40 characters.';
	}
	if (confirm !== password) {
		errors.confirm = 'Passwords do not match.';
	}
	return errors;
}
