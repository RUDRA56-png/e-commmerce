package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "categories") @Getter @Setter
public class Category extends BaseEntity {
    @Column(nullable = false, unique = true, length = 100) private String name;
    @Column(length = 500) private String description;
    private String imageUrl;
}
