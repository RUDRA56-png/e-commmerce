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

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Order> findByIdAndUserId(Long id, Long userId);
    Page<Order> findByStatus(OrderStatus status, Pageable p);
    List<Order> findTop5ByOrderByCreatedAtDesc();
    long countByStatus(OrderStatus status);

    @Query("select coalesce(sum(o.totalAmount),0) from Order o where o.status not in (com.ecommerce.enums.OrderStatus.PENDING, com.ecommerce.enums.OrderStatus.CANCELLED, com.ecommerce.enums.OrderStatus.RETURNED)")
    BigDecimal totalRevenue();

    @Query("select o.status, count(o) from Order o group by o.status")
    List<Object[]> countByStatusGrouped();

    @Query("select year(o.createdAt), month(o.createdAt), coalesce(sum(o.totalAmount),0), count(o) from Order o " +
           "where o.status not in (com.ecommerce.enums.OrderStatus.PENDING, com.ecommerce.enums.OrderStatus.CANCELLED, com.ecommerce.enums.OrderStatus.RETURNED) " +
           "and o.createdAt >= :from and o.createdAt < :to group by year(o.createdAt), month(o.createdAt) order by year(o.createdAt), month(o.createdAt)")
    List<Object[]> monthlySales(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(o.totalAmount),0), count(o) from Order o " +
           "where o.status not in (com.ecommerce.enums.OrderStatus.PENDING, com.ecommerce.enums.OrderStatus.CANCELLED, com.ecommerce.enums.OrderStatus.RETURNED) " +
           "and o.createdAt >= :from and o.createdAt < :to")
    List<Object[]> salesBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select oi.productName, sum(oi.quantity), sum(oi.lineTotal) from OrderItem oi " +
           "where oi.order.status not in (com.ecommerce.enums.OrderStatus.PENDING, com.ecommerce.enums.OrderStatus.CANCELLED, com.ecommerce.enums.OrderStatus.RETURNED) " +
           "group by oi.productName order by sum(oi.quantity) desc")
    List<Object[]> topProducts(Pageable p);

    @Query("select count(oi) > 0 from OrderItem oi where oi.order.user.id = :uid and oi.product.id = :pid and oi.order.status = :status")
    boolean hasPurchased(@Param("uid") Long uid, @Param("pid") Long pid, @Param("status") OrderStatus status);
}
