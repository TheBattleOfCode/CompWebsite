package com.comp.web.security;

import com.comp.web.service.impl.UserDetailsImpl;

/** Who is making a request, reduced to what permission checks need. */
public record CurrentUser(Long id, boolean admin, boolean moderator) {

    public static CurrentUser of(UserDetailsImpl user) {
        boolean admin = hasRole(user, "ROLE_ADMIN");
        return new CurrentUser(user.getId(), admin, admin || hasRole(user, "ROLE_MODERATOR"));
    }

    private static boolean hasRole(UserDetailsImpl user, String role) {
        return user.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }

    /** Admins may edit any problem; moderators only their own. */
    public boolean canEditProblemOf(Long authorId) {
        return admin || (moderator && id.equals(authorId));
    }
}
