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

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.razorpayOrderId = :rid")
    Optional<Payment> lockByRazorpayOrderId(@Param("rid") String rid);
    Optional<Payment> findTopByOrderIdOrderByIdDesc(Long orderId);
    Optional<Payment> findTopByOrderIdAndStatusOrderByIdDesc(Long orderId, PaymentStatus status);
    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<Payment> findByStatus(PaymentStatus status, Pageable p);
}
