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

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductIdOrderByCreatedAtDesc(Long productId);
    List<Review> findTop6ByOrderByCreatedAtDesc();
    boolean existsByUserIdAndProductId(Long userId, Long productId);
    @Query("select coalesce(avg(r.rating),0) from Review r where r.product.id = :pid")
    Double averageRating(@Param("pid") Long pid);
    long countByProductId(Long productId);
    @org.springframework.data.jpa.repository.Modifying
    @Query("delete from Review r where r.product.id = :pid")
    void deleteByProductId(@Param("pid") Long pid);
}
