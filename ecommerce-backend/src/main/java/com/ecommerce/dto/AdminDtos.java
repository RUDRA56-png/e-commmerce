package com.ecommerce.dto;

import com.ecommerce.entity.Coupon;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class AdminDtos {
    private AdminDtos() {}

    public record CouponRequest(
            @NotBlank @Size(max = 40) String code,
            @NotNull @DecimalMin("1") @DecimalMax("100") BigDecimal discountPercent,
            @NotNull @DecimalMin("0") BigDecimal minOrderValue,
            @NotNull LocalDate expiryDate,
            @Min(1) Integer usageLimit,
            boolean active) {}

    public record CouponResponse(Long id, String code, BigDecimal discountPercent, BigDecimal minOrderValue, LocalDate expiryDate,
                                 Integer usageLimit, int usedCount, boolean active) {
        public static CouponResponse from(Coupon c) {
            return new CouponResponse(c.getId(), c.getCode(), c.getDiscountPercent(), c.getMinOrderValue(), c.getExpiryDate(),
                    c.getUsageLimit(), c.getUsedCount(), c.isActive());
        }
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 100) String fullName,
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be exactly 10 digits") String mobile,
            @NotBlank @Pattern(regexp = AuthDtos.PASSWORD_RULE, message = AuthDtos.PASSWORD_MSG) String password,
            boolean admin) {}

    public record MonthlySales(int year, int month, BigDecimal revenue, long orders) {}
    public record TopProduct(String name, long unitsSold, BigDecimal revenue) {}

    public record DashboardResponse(BigDecimal totalRevenue, long totalOrders, long totalCustomers, long totalProducts,
                                    long pendingOrders, long lowStockProducts, List<MonthlySales> monthlySales,
                                    Map<String, Long> orderStatusCounts, List<TopProduct> topProducts,
                                    List<OrderDtos.OrderResponse> recentOrders, List<AuthDtos.UserResponse> recentCustomers) {}

    public record ReportResponse(LocalDate from, LocalDate to, BigDecimal revenue, long orders, List<MonthlySales> monthly, List<TopProduct> topProducts) {}
}
