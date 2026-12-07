package com.ecommerce.repository;
import com.ecommerce.entity.*;
import com.ecommerce.enums.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByMobile(String mobile);
    List<User> findTop5ByOrderByCreatedAtDesc();
    Page<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String name, String email, Pageable p);
    @Query("select count(u) from User u where u.id not in (select u2.id from User u2 join u2.roles r where r.name = com.ecommerce.enums.RoleName.ROLE_ADMIN)")
    long countCustomers();
    @Query("select distinct u from User u join u.roles r where r.name = com.ecommerce.enums.RoleName.ROLE_ADMIN order by u.id")
    List<User> findAdmins();
}
