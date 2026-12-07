package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity @Table(name = "coupons") @Getter @Setter
public class Coupon extends BaseEntity {
    @Column(nullable = false, unique = true, length = 40) private String code;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal discountPercent;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal minOrderValue = BigDecimal.ZERO;
    @Column(nullable = false) private LocalDate expiryDate;
    private Integer usageLimit;
    @Column(nullable = false) private int usedCount = 0;
    @Column(nullable = false) private boolean active = true;
}
