/** ISO 3166-1 alpha-2 codes. Names come from the browser, in the user's language. */
const CODES = (
	'AD AE AF AG AL AM AO AR AT AU AZ BA BB BD BE BF BG BH BI BJ BN BO BR BS BT BW BY BZ CA CD CF CG CH CI CL ' +
	'CM CN CO CR CU CV CY CZ DE DJ DK DM DO DZ EC EE EG ER ES ET FI FJ FM FR GA GB GD GE GH GM GN GQ GR GT GW ' +
	'GY HK HN HR HT HU ID IE IL IN IQ IR IS IT JM JO JP KE KG KH KI KM KN KP KR KW KZ LA LB LC LI LK LR LS LT ' +
	'LU LV LY MA MC MD ME MG MH MK ML MM MN MR MT MU MV MW MX MY MZ NA NE NG NI NL NO NP NR NZ OM PA PE PG PH ' +
	'PK PL PS PT PW PY QA RO RS RU RW SA SB SC SD SE SG SI SK SL SM SN SO SR SS ST SV SY SZ TD TG TH TJ TL TM ' +
	'TN TO TR TT TV TW TZ UA UG US UY UZ VA VC VE VN VU WS XK YE ZA ZM ZW'
).split(' ');

let displayNames = null;
try {
	displayNames = new Intl.DisplayNames(undefined, { type: 'region' });
} catch {
	displayNames = null;
}

export function countryName(code) {
	if (!code) {
		return '';
	}
	try {
		return displayNames?.of(code) ?? code;
	} catch {
		return code;
	}
}

/** Unicode flag emoji for a two-letter code. */
export function countryFlag(code) {
	if (!code || code.length !== 2) {
		return '';
	}
	return String.fromCodePoint(...[...code.toUpperCase()].map((c) => 0x1f1e6 + c.charCodeAt(0) - 65));
}

export const COUNTRIES = CODES.map((code) => ({ code, name: countryName(code) })).sort((a, b) =>
	a.name.localeCompare(b.name)
);
