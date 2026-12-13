import { Alert, Box, Chip, CircularProgress, Stack, Typography } from '@mui/material';
import PropTypes from 'prop-types';
import { useMemo } from 'react';
import { Remarkable } from 'remarkable';

import { getErrorMessage } from '../utils/errors';
import { difficultyBand } from '../utils/problems';

export function Loading({ label = 'Loading…' }) {
	return (
		<Box role="status" sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 2, py: 6 }}>
			<CircularProgress size={28} />
			<Typography color="text.secondary">{label}</Typography>
		</Box>
	);
}

Loading.propTypes = { label: PropTypes.string };

export function ErrorAlert({ error, fallback }) {
	if (!error) {
		return null;
	}
	return (
		<Alert severity="error" sx={{ my: 2 }}>
			{getErrorMessage(error, fallback)}
		</Alert>
	);
}

ErrorAlert.propTypes = { error: PropTypes.object, fallback: PropTypes.string };

export function PageHeader({ title, subtitle, action }) {
	return (
		<Stack
			direction={{ xs: 'column', sm: 'row' }}
			spacing={2}
			alignItems={{ sm: 'center' }}
			justifyContent="space-between"
			sx={{ mb: 3 }}
		>
			<Box>
				<Typography variant="h4" component="h1">
					{title}
				</Typography>
				{subtitle && <Typography color="text.secondary">{subtitle}</Typography>}
			</Box>
			{action}
		</Stack>
	);
}

PageHeader.propTypes = { title: PropTypes.node.isRequired, subtitle: PropTypes.node, action: PropTypes.node };

export function DifficultyChip({ level }) {
	const band = difficultyBand(level);
	return <Chip size="small" color={band.color} variant="outlined" label={`${band.label} · ${level}/10`} />;
}

DifficultyChip.propTypes = { level: PropTypes.number.isRequired };

// Raw HTML is disabled, so problem descriptions cannot inject markup or scripts; Remarkable also refuses
// javascript: links.
const markdown = new Remarkable({ html: false, linkify: true, breaks: true });

export function Markdown({ source }) {
	const html = useMemo(() => markdown.render(source ?? ''), [source]);
	return (
		<Box
			className="markdown"
			sx={{ '& pre': { p: 1.5, bgcolor: 'action.hover', borderRadius: 1, overflowX: 'auto' }, '& p': { my: 1 } }}
			dangerouslySetInnerHTML={{ __html: html }}
		/>
	);
}

Markdown.propTypes = { source: PropTypes.string };

/** Monospace block for inputs and outputs. */
export function CodeBlock({ children, label }) {
	return (
		<Box
			component="pre"
			aria-label={label}
			sx={{
				m: 0,
				p: 1.5,
				bgcolor: 'action.hover',
				borderRadius: 1,
				fontFamily: 'ui-monospace, SFMono-Regular, Menlo, Consolas, monospace',
				fontSize: 14,
				whiteSpace: 'pre-wrap',
				wordBreak: 'break-all',
				maxHeight: 320,
				overflow: 'auto',
			}}
		>
			{children}
		</Box>
	);
}

CodeBlock.propTypes = { children: PropTypes.node, label: PropTypes.string };
