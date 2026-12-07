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

public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
    boolean existsByJtiAndRevokedFalse(String jti);
    Optional<UserSession> findByJti(String jti);
}
