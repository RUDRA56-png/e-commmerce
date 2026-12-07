package com.ecommerce.controller;

import com.ecommerce.dto.AuthDtos.*;
import com.ecommerce.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register") public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(auth.register(r)); }
    @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }
    @PostMapping("/logout") public Map<String, String> logout(@RequestHeader(value = "Authorization", required = false) String h) { auth.logout(h); return Map.of("message", "Logged out"); }
    @PostMapping("/forgot-password") public Map<String, String> forgot(@Valid @RequestBody ForgotPasswordRequest r) { auth.forgotPassword(r); return Map.of("message", "If the email is registered, an OTP has been sent"); }
    @PostMapping("/verify-otp") public Map<String, String> verify(@Valid @RequestBody VerifyOtpRequest r) { auth.verifyOtp(r); return Map.of("message", "OTP verified"); }
    @PostMapping("/reset-password") public Map<String, String> reset(@Valid @RequestBody ResetPasswordRequest r) { auth.resetPassword(r); return Map.of("message", "Password reset successful"); }
    @PutMapping("/change-password") public Map<String, String> change(@Valid @RequestBody ChangePasswordRequest r) { auth.changePassword(r); return Map.of("message", "Password changed"); }
    @GetMapping("/me") public UserResponse me() { return auth.me(); }
    @PutMapping("/me") public UserResponse update(@Valid @RequestBody UpdateProfileRequest r) { return auth.updateProfile(r); }
}
