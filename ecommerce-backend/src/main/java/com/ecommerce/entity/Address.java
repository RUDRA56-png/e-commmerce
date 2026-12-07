package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "addresses") @Getter @Setter
public class Address extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @Column(nullable = false) private String fullName;
    @Column(nullable = false, length = 10) private String mobile;
    @Column(nullable = false) private String houseNumber;
    @Column(nullable = false) private String street;
    @Column(nullable = false) private String city;
    @Column(nullable = false) private String state;
    @Column(nullable = false, length = 6) private String pinCode;
    @Column(nullable = false) private String country = "India";
    @Column(nullable = false) private boolean defaultAddress = false;
}
