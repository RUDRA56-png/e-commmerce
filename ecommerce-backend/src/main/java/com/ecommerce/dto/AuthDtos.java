package com.ecommerce.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}
    public static final String PASSWORD_RULE = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$";
    public static final String PASSWORD_MSG = "Password must be 8+ chars with uppercase, lowercase, number and special character";

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 100, message = "Full name must be 3-100 characters") String fullName,
            @NotBlank @Email(message = "Invalid email format") String email,
            @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be exactly 10 digits") String mobile,
            @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MSG) String password,
            @NotBlank String confirmPassword) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record ForgotPasswordRequest(@NotBlank @Email String email) {}
    public record VerifyOtpRequest(@NotBlank @Email String email, @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be 6 digits") String otp) {}
    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be 6 digits") String otp,
            @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MSG) String newPassword,
            @NotBlank String confirmPassword) {}
    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MSG) String newPassword,
            @NotBlank String confirmPassword) {}
    public record UpdateProfileRequest(
            @NotBlank @Size(min = 3, max = 100) String fullName,
            @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be exactly 10 digits") String mobile) {}

    public record UserResponse(Long id, String fullName, String email, String mobile, boolean active, List<String> roles) {}
    public record AuthResponse(String token, UserResponse user) {}
}
