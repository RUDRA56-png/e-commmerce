package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

/** One row per issued JWT (jti). Logout revokes the row, so the token stops working immediately. */
@Entity @Table(name = "sessions") @Getter @Setter
public class UserSession extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id")
    private User user;
    @Column(nullable = false, unique = true, length = 64) private String jti;
    @Column(nullable = false) private LocalDateTime expiresAt;
    @Column(nullable = false) private boolean revoked = false;
}
