package com.ecommerce.controller;

import com.ecommerce.dto.AdminDtos.CreateUserRequest;
import com.ecommerce.dto.AuthDtos.*;
import com.ecommerce.service.AdminService;
import com.ecommerce.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin-only authentication and user management, separate from the customer /api/auth endpoints.
 * Only /api/admin/auth/login is public; everything else here requires ROLE_ADMIN (SecurityConfig).
 */
@RestController @RequestMapping("/api/admin")
public class AdminAuthController {
    private final AuthService auth; private final AdminService admin;
    public AdminAuthController(AuthService auth, AdminService admin) { this.auth = auth; this.admin = admin; }

    @PostMapping("/auth/login") public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.adminLogin(r); }
    @PostMapping("/auth/logout") public Map<String, String> logout(@RequestHeader(value = "Authorization", required = false) String h) { auth.logout(h); return Map.of("message", "Logged out"); }
    @GetMapping("/auth/me") public UserResponse me() { return auth.me(); }
    @PutMapping("/auth/change-password") public Map<String, String> change(@Valid @RequestBody ChangePasswordRequest r) { auth.changePassword(r); return Map.of("message", "Password changed"); }

    @GetMapping("/admins") public List<UserResponse> admins() { return admin.admins(); }
    /** Create a customer (admin=false) or another admin (admin=true). */
    @PostMapping("/users") public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(admin.createUser(r)); }
}
