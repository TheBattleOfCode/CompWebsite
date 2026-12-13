import { Box, Button, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';

export default function NotFoundPage() {
	return (
		<Box sx={{ textAlign: 'center', py: 10 }}>
			<Typography variant="h3" component="h1" gutterBottom>
				404
			</Typography>
			<Typography color="text.secondary" sx={{ mb: 3 }}>
				This page does not exist.
			</Typography>
			<Button component={RouterLink} to="/problems" variant="contained">
				Back to problems
			</Button>
		</Box>
	);
}
