import PropTypes from 'prop-types';
import { useSelector } from 'react-redux';
import { Navigate, useLocation } from 'react-router-dom';

import { selectCurrentUser, selectRoles } from '../features/auth/authSlice';

/**
 * Shows its children to signed-in users holding one of `roles` (any signed-in user when empty).
 * Others go to the sign-in page, which brings them back here afterwards.
 */
export default function RequireAuth({ children, roles = [] }) {
	const user = useSelector(selectCurrentUser);
	const userRoles = useSelector(selectRoles);
	const location = useLocation();

	if (!user) {
		return <Navigate to="/login" state={{ from: location.pathname + location.search }} replace />;
	}
	if (roles.length > 0 && !roles.some((role) => userRoles.includes(role))) {
		return <Navigate to="/problems" replace />;
	}
	return children;
}

RequireAuth.propTypes = {
	children: PropTypes.node.isRequired,
	roles: PropTypes.arrayOf(PropTypes.string),
};
