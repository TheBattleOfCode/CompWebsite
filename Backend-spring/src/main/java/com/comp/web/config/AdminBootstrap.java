package com.comp.web.config;

import com.comp.web.model.entity.ERole;
import com.comp.web.model.entity.Role;
import com.comp.web.model.entity.User;
import com.comp.web.repository.RoleRepository;
import com.comp.web.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Creates the first admin account. Sign-up only makes plain users, so without this nobody could grant
 * roles. Runs only when ADMIN_USERNAME and ADMIN_PASSWORD are set and no admin exists yet; it never
 * changes an existing account.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;
    private final String email;

    public AdminBootstrap(UserRepository users, RoleRepository roles, PasswordEncoder encoder,
                          @Value("${app.admin.username:}") String username,
                          @Value("${app.admin.password:}") String password,
                          @Value("${app.admin.email:}") String email) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.username = username;
        this.password = password;
        this.email = email;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (username.isBlank() || password.isBlank()) {
            return;
        }
        if (users.countByRole(ERole.ROLE_ADMIN) > 0) {
            return;
        }
        if (users.existsByUsernameIgnoreCase(username)) {
            log.warn("ADMIN_USERNAME '{}' already exists and is not an admin; leaving it unchanged", username);
            return;
        }
        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD must be at least 8 characters; no admin created");
            return;
        }
        String mail = email.isBlank() ? username + "@localhost" : email.trim().toLowerCase(Locale.ROOT);
        User admin = new User(username.trim(), mail, encoder.encode(password));
        Set<Role> set = new HashSet<>();
        set.add(roles.findByName(ERole.ROLE_USER).orElseThrow());
        set.add(roles.findByName(ERole.ROLE_MODERATOR).orElseThrow());
        set.add(roles.findByName(ERole.ROLE_ADMIN).orElseThrow());
        admin.setRoles(set);
        admin.setTotalScore(0);
        users.save(admin);
        log.info("Created the first admin account '{}'", admin.getUsername());
    }
}
