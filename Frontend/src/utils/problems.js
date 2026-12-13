export const PROBLEM_TYPES = [
	{ value: 'NUMBER_GEN', label: 'Number generation' },
	{ value: 'CODING', label: 'Coding' },
	{ value: 'MATH', label: 'Math' },
	{ value: 'KNOWLEDGE', label: 'Knowledge' },
];

export function problemTypeLabel(type) {
	return PROBLEM_TYPES.find((t) => t.value === type)?.label ?? type;
}

/** Difficulty 1-10 grouped into three bands, for colour and wording. */
export function difficultyBand(level) {
	if (level <= 3) {
		return { label: 'Easy', color: 'success' };
	}
	if (level <= 6) {
		return { label: 'Medium', color: 'warning' };
	}
	return { label: 'Hard', color: 'error' };
}

export function formatDate(value) {
	if (!value) {
		return '';
	}
	const date = new Date(value);
	return Number.isNaN(date.getTime()) ? '' : date.toLocaleString();
}
