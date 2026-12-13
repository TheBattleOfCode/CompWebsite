import { Brightness4, Brightness7, Code, Menu as MenuIcon } from '@mui/icons-material';
import {
	AppBar,
	Avatar,
	Box,
	Button,
	Container,
	Divider,
	IconButton,
	Menu,
	MenuItem,
	Toolbar,
	Tooltip,
	Typography,
} from '@mui/material';
import PropTypes from 'prop-types';
import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { NavLink, useNavigate } from 'react-router-dom';

import { loggedOut, selectCurrentUser, selectIsAdmin, selectIsModerator } from '../features/auth/authSlice';
import { apiSlice, useLogoutMutation } from '../services/api';

function useNavItems() {
	const user = useSelector(selectCurrentUser);
	const isModerator = useSelector(selectIsModerator);
	const isAdmin = useSelector(selectIsAdmin);
	if (!user) {
		return [];
	}
	const items = [
		{ to: '/problems', label: 'Problems' },
		{ to: '/standings', label: 'Standings' },
		{ to: '/submissions', label: 'My submissions' },
	];
	if (isModerator) {
		items.push({ to: '/problems/new', label: 'New problem' });
	}
	if (isAdmin) {
		items.push({ to: '/admin', label: 'Admin' });
	}
	return items;
}

export default function Navbar({ themeMode, onToggleTheme }) {
	const user = useSelector(selectCurrentUser);
	const items = useNavItems();
	const dispatch = useDispatch();
	const navigate = useNavigate();
	const [logout] = useLogoutMutation();
	const [navAnchor, setNavAnchor] = useState(null);
	const [userAnchor, setUserAnchor] = useState(null);

	const handleLogout = async () => {
		setUserAnchor(null);
		try {
			await logout().unwrap();
		} catch {
			// Signing out locally is what matters; the server session expires on its own.
		}
		dispatch(loggedOut());
		dispatch(apiSlice.util.resetApiState());
		navigate('/login');
	};

	const go = (to) => {
		setNavAnchor(null);
		setUserAnchor(null);
		navigate(to);
	};

	return (
		<AppBar position="sticky" color="default" elevation={0} sx={{ borderBottom: 1, borderColor: 'divider' }}>
			<Container maxWidth="lg">
				<Toolbar disableGutters sx={{ gap: 1 }}>
					{items.length > 0 && (
						<IconButton
							aria-label="Open navigation"
							sx={{ display: { md: 'none' } }}
							onClick={(e) => setNavAnchor(e.currentTarget)}
						>
							<MenuIcon />
						</IconButton>
					)}
					<Code color="primary" />
					<Typography
						variant="h6"
						component={NavLink}
						to={user ? '/problems' : '/login'}
						sx={{ fontWeight: 800, color: 'inherit', textDecoration: 'none', mr: 2 }}
					>
						Battle of Code
					</Typography>

					<Box sx={{ display: { xs: 'none', md: 'flex' }, gap: 0.5, flexGrow: 1 }}>
						{items.map((item) => (
							<Button
								key={item.to}
								component={NavLink}
								to={item.to}
								end
								color="inherit"
								sx={{ '&.active': { color: 'primary.main', bgcolor: 'action.selected' } }}
							>
								{item.label}
							</Button>
						))}
					</Box>
					<Box sx={{ flexGrow: { xs: 1, md: 0 } }} />

					<Tooltip title={themeMode === 'dark' ? 'Light mode' : 'Dark mode'}>
						<IconButton aria-label="Toggle colour theme" onClick={onToggleTheme}>
							{themeMode === 'dark' ? <Brightness7 /> : <Brightness4 />}
						</IconButton>
					</Tooltip>

					{user ? (
						<>
							<IconButton aria-label="Account menu" onClick={(e) => setUserAnchor(e.currentTarget)}>
								<Avatar sx={{ width: 32, height: 32, bgcolor: 'primary.main' }}>
									{user.username.charAt(0).toUpperCase()}
								</Avatar>
							</IconButton>
							<Menu anchorEl={userAnchor} open={Boolean(userAnchor)} onClose={() => setUserAnchor(null)}>
								<MenuItem disabled>
									<Typography variant="body2">Signed in as {user.username}</Typography>
								</MenuItem>
								<Divider />
								<MenuItem onClick={() => go('/profile')}>Profile</MenuItem>
								<MenuItem onClick={handleLogout}>Sign out</MenuItem>
							</Menu>
						</>
					) : (
						<>
							<Button component={NavLink} to="/login" color="inherit">
								Sign in
							</Button>
							<Button component={NavLink} to="/register" variant="contained">
								Sign up
							</Button>
						</>
					)}

					<Menu anchorEl={navAnchor} open={Boolean(navAnchor)} onClose={() => setNavAnchor(null)}>
						{items.map((item) => (
							<MenuItem key={item.to} onClick={() => go(item.to)}>
								{item.label}
							</MenuItem>
						))}
					</Menu>
				</Toolbar>
			</Container>
		</AppBar>
	);
}

Navbar.propTypes = {
	themeMode: PropTypes.oneOf(['light', 'dark']).isRequired,
	onToggleTheme: PropTypes.func.isRequired,
};
