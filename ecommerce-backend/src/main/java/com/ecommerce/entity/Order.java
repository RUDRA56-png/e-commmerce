package com.ecommerce.entity;

import com.ecommerce.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "orders") @Getter @Setter
public class Order extends BaseEntity {
    @Column(nullable = false, unique = true, length = 40) private String orderNumber;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private OrderStatus status = OrderStatus.PENDING;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal subtotal;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal discountAmount;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal shippingAmount;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal totalAmount;
    private String couponCode;
    @Column(length = 80) private String courier;
    @Column(length = 80) private String trackingNumber;

    // Delivery address snapshot (so later address edits never change past orders)
    @Column(nullable = false) private String shipName;
    @Column(nullable = false) private String shipMobile;
    @Column(nullable = false, length = 500) private String shipAddress;
    @Column(nullable = false) private String shipCity;
    @Column(nullable = false) private String shipState;
    @Column(nullable = false) private String shipPinCode;
    @Column(nullable = false) private String shipCountry;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();
}
