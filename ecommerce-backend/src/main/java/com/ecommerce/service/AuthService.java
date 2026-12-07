package com.ecommerce.service;

import com.ecommerce.dto.AuthDtos.*;
import com.ecommerce.entity.*;
import com.ecommerce.enums.RoleName;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.repository.*;
import com.ecommerce.security.CurrentUser;
import com.ecommerce.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_OTP_ATTEMPTS = 5;
    private final SecureRandom random = new SecureRandom();

    private final UserRepository users; private final RoleRepository roles; private final PasswordEncoder encoder;
    private final AuthenticationManager authManager; private final JwtService jwt; private final UserSessionRepository sessions;
    private final PasswordResetOtpRepository otps; private final CurrentUser currentUser;

    public AuthService(UserRepository users, RoleRepository roles, PasswordEncoder encoder, AuthenticationManager authManager,
                       JwtService jwt, UserSessionRepository sessions, PasswordResetOtpRepository otps, CurrentUser currentUser) {
        this.users = users; this.roles = roles; this.encoder = encoder; this.authManager = authManager;
        this.jwt = jwt; this.sessions = sessions; this.otps = otps; this.currentUser = currentUser;
    }

    public static UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getMobile(), u.isActive(),
                u.getRoles().stream().map(r -> r.getName().name()).sorted().toList());
    }

    @Transactional
    public UserResponse register(RegisterRequest r) {
        if (!r.password().equals(r.confirmPassword())) throw new BadRequestException("Passwords do not match");
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new BadRequestException("Email is already registered");
        if (users.existsByMobile(r.mobile())) throw new BadRequestException("Mobile number is already registered");
        User u = new User();
        u.setFullName(r.fullName().trim()); u.setEmail(email); u.setMobile(r.mobile());
        u.setPassword(encoder.encode(r.password()));
        u.getRoles().add(roles.findByName(RoleName.ROLE_USER).orElseThrow());
        return toResponse(users.save(u));
    }

    @Transactional
    public AuthResponse login(LoginRequest r) { return issueToken(r, false); }

    /** Separate admin login: valid credentials of a non-admin account are rejected with 403. */
    @Transactional
    public AuthResponse adminLogin(LoginRequest r) { return issueToken(r, true); }

    private AuthResponse issueToken(LoginRequest r, boolean adminOnly) {
        String email = r.email().trim().toLowerCase();
        authManager.authenticate(new UsernamePasswordAuthenticationToken(email, r.password()));  // throws on failure
        User u = users.findByEmail(email).orElseThrow();
        boolean isAdmin = u.getRoles().stream().anyMatch(x -> x.getName() == RoleName.ROLE_ADMIN);
        if (adminOnly && !isAdmin) throw new AccessDeniedException("Admin access only");
        if (!adminOnly && isAdmin) throw new BadRequestException("This is an admin account. Please use the admin sign-in page (/admin/login).");
        String jti = UUID.randomUUID().toString();
        UserSession s = new UserSession();
        s.setUser(u); s.setJti(jti); s.setExpiresAt(LocalDateTime.now().plusNanos(jwt.getExpirationMs() * 1_000_000L));
        sessions.save(s);
        return new AuthResponse(jwt.generate(email, jti), toResponse(u));
    }

    @Transactional
    public void logout(String bearer) {
        if (bearer == null || !bearer.startsWith("Bearer ")) return;
        try {
            Claims c = jwt.parse(bearer.substring(7));
            sessions.findByJti(c.getId()).ifPresent(s -> s.setRevoked(true));
        } catch (JwtException ignored) { }
    }

    public UserResponse me() { return toResponse(currentUser.get()); }

    @Transactional
    public UserResponse updateProfile(UpdateProfileRequest r) {
        User u = currentUser.get();
        if (!u.getMobile().equals(r.mobile()) && users.existsByMobile(r.mobile()))
            throw new BadRequestException("Mobile number is already registered");
        u.setFullName(r.fullName().trim()); u.setMobile(r.mobile());
        return toResponse(users.save(u));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest r) {
        User u = currentUser.get();
        if (!encoder.matches(r.currentPassword(), u.getPassword())) throw new BadRequestException("Current password is incorrect");
        if (!r.newPassword().equals(r.confirmPassword())) throw new BadRequestException("Passwords do not match");
        if (encoder.matches(r.newPassword(), u.getPassword())) throw new BadRequestException("New password must differ from the current one");
        u.setPassword(encoder.encode(r.newPassword()));
    }

    /** Always answers the same way so the endpoint cannot be used to discover registered emails. */
    @Transactional
    public void forgotPassword(ForgotPasswordRequest r) {
        String email = r.email().trim().toLowerCase();
        if (!users.existsByEmail(email)) return;
        String otp = String.format("%06d", random.nextInt(1_000_000));
        PasswordResetOtp o = new PasswordResetOtp();
        o.setEmail(email); o.setOtpHash(encoder.encode(otp)); o.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        otps.save(o);
        // TODO(production): send via email/SMS provider (JavaMailSender, SES, MSG91...). Never log OTPs in production.
        log.warn("[DEV ONLY] Password reset OTP for {} is {}", email, otp);
    }

    private PasswordResetOtp validOtp(String email, String otp) {
        PasswordResetOtp o = otps.findTopByEmailOrderByIdDesc(email.trim().toLowerCase())
                .orElseThrow(() -> new BadRequestException("Invalid or expired OTP"));
        if (o.isUsed() || o.getExpiresAt().isBefore(LocalDateTime.now()) || o.getAttempts() >= MAX_OTP_ATTEMPTS)
            throw new BadRequestException("Invalid or expired OTP");
        if (!encoder.matches(otp, o.getOtpHash())) {
            o.setAttempts(o.getAttempts() + 1);
            throw new BadRequestException("Invalid or expired OTP");
        }
        return o;
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void verifyOtp(VerifyOtpRequest r) { validOtp(r.email(), r.otp()).setVerified(true); }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void resetPassword(ResetPasswordRequest r) {
        if (!r.newPassword().equals(r.confirmPassword())) throw new BadRequestException("Passwords do not match");
        PasswordResetOtp o = validOtp(r.email(), r.otp());
        if (!o.isVerified()) throw new BadRequestException("OTP has not been verified");
        User u = users.findByEmail(r.email().trim().toLowerCase()).orElseThrow(() -> new BadRequestException("Invalid request"));
        u.setPassword(encoder.encode(r.newPassword()));
        o.setUsed(true);
    }
}
