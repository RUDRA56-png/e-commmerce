package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.HashSet;
import java.util.Set;

@Entity @Table(name = "users") @Getter @Setter
public class User extends BaseEntity {
    @Column(nullable = false, length = 100) private String fullName;
    @Column(nullable = false, unique = true) private String email;
    @Column(nullable = false, unique = true, length = 10) private String mobile;
    @Column(nullable = false) private String password;
    @Column(nullable = false) private boolean active = true;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();
}
