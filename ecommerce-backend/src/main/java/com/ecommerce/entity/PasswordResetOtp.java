package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name = "password_reset_otps") @Getter @Setter
public class PasswordResetOtp extends BaseEntity {
    @Column(nullable = false) private String email;
    @Column(nullable = false) private String otpHash;
    @Column(nullable = false) private LocalDateTime expiresAt;
    @Column(nullable = false) private boolean verified = false;
    @Column(nullable = false) private boolean used = false;
    @Column(nullable = false) private int attempts = 0;
}
