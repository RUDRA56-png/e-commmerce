package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "products") @Getter @Setter
public class Product extends BaseEntity {
    @Column(nullable = false) private String name;
    @Column(columnDefinition = "TEXT") private String description;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "category_id")
    private Category category;
    private String brand;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(precision = 12, scale = 2) private BigDecimal discountPrice;
    /** Persisted effective price (discountPrice if set, else price) – used for sorting/filtering. */
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal finalPrice;
    @Column(nullable = false) private int stockQuantity;
    @Column(nullable = false, precision = 3, scale = 2) private BigDecimal rating = BigDecimal.ZERO;
    @Column(nullable = false) private int ratingCount = 0;
    @Column(nullable = false) private int soldCount = 0;
    @Column(nullable = false) private boolean active = true;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ProductImage> images = new ArrayList<>();

    @PrePersist @PreUpdate
    void computeFinalPrice() { finalPrice = discountPrice != null ? discountPrice : price; }
}
