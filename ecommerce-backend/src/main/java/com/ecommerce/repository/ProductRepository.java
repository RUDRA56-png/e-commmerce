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

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id in :ids order by p.id")
    List<Product> lockAllByIdIn(@Param("ids") Collection<Long> ids);
    long countByCategoryIdAndActiveTrue(Long categoryId);
    List<Product> findTop4ByActiveTrueAndNameContainingIgnoreCase(String name);
    List<Product> findTop4ByActiveTrueAndCategoryNameContainingIgnoreCase(String name);
    long countByActiveTrue();
    long countByActiveTrueAndStockQuantityLessThanEqual(int threshold);
    List<Product> findByActiveTrueAndStockQuantityLessThanEqualOrderByStockQuantityAsc(int threshold);
}
