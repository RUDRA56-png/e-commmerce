package com.ecommerce.entity;

import com.ecommerce.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/** Stores only Razorpay identifiers and status – never card numbers, CVV or UPI PINs. */
@Entity @Table(name = "payments") @Getter @Setter
public class Payment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id") private Order order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @Column(nullable = false, unique = true) private String razorpayOrderId;
    @Column(unique = true) private String razorpayPaymentId;
    @Column(length = 512) private String razorpaySignature;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private PaymentStatus status = PaymentStatus.CREATED;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency = "INR";
    private String method;
    private String refundId;
    @Column(length = 500) private String failureReason;
}
