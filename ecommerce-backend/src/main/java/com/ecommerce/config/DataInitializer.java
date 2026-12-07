package com.ecommerce.config;

import com.ecommerce.entity.Role;
import com.ecommerce.entity.User;
import com.ecommerce.enums.RoleName;
import com.ecommerce.repository.RoleRepository;
import com.ecommerce.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds the two roles and one admin account (credentials from environment variables). */
@Component
public class DataInitializer implements CommandLineRunner {
    private final RoleRepository roles; private final UserRepository users; private final PasswordEncoder enc;
    @Value("${app.admin.email}") String adminEmail;
    @Value("${app.admin.password:}") String adminPassword;
    @Value("${app.admin.mobile}") String adminMobile;

    public DataInitializer(RoleRepository roles, UserRepository users, PasswordEncoder enc) {
        this.roles = roles; this.users = users; this.enc = enc;
    }

    @Override @Transactional
    public void run(String... args) {
        for (RoleName n : RoleName.values()) {
            if (roles.findByName(n).isEmpty()) { Role r = new Role(); r.setName(n); roles.save(r); }
        }
        if (!adminPassword.isBlank() && !users.existsByEmail(adminEmail.toLowerCase())) {
            User u = new User();
            u.setFullName("Store Admin"); u.setEmail(adminEmail.toLowerCase()); u.setMobile(adminMobile);
            u.setPassword(enc.encode(adminPassword));
            u.getRoles().add(roles.findByName(RoleName.ROLE_ADMIN).orElseThrow());
            u.getRoles().add(roles.findByName(RoleName.ROLE_USER).orElseThrow());
            users.save(u);
        }
    }
}
