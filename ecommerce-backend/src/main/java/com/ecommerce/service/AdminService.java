package com.ecommerce.service;

import com.ecommerce.dto.AdminDtos.*;
import com.ecommerce.dto.AuthDtos.UserResponse;
import com.ecommerce.dto.CatalogDtos.PageResponse;
import com.ecommerce.entity.Coupon;
import com.ecommerce.entity.User;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.enums.RoleName;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminService {
    private final UserRepository users; private final ProductRepository products; private final OrderRepository orders;
    private final CouponRepository coupons; private final OrderService orderService; private final CurrentUser currentUser;
    @Value("${app.inventory.low-stock-threshold}") private int lowStock;

    private final RoleRepository roles; private final PasswordEncoder encoder;

    public AdminService(UserRepository users, ProductRepository products, OrderRepository orders, CouponRepository coupons,
                        OrderService orderService, CurrentUser currentUser, RoleRepository roles, PasswordEncoder encoder) {
        this.roles = roles; this.encoder = encoder;
        this.users = users; this.products = products; this.orders = orders; this.coupons = coupons; this.orderService = orderService; this.currentUser = currentUser;
    }

    private List<MonthlySales> monthly(LocalDateTime from, LocalDateTime to) {
        return orders.monthlySales(from, to).stream()
                .map(r -> new MonthlySales(((Number) r[0]).intValue(), ((Number) r[1]).intValue(), (BigDecimal) r[2], ((Number) r[3]).longValue())).toList();
    }

    private List<TopProduct> top(int n) {
        return orders.topProducts(PageRequest.of(0, n)).stream()
                .map(r -> new TopProduct((String) r[0], ((Number) r[1]).longValue(), (BigDecimal) r[2])).toList();
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        LocalDate first = LocalDate.now().withDayOfMonth(1).minusMonths(11);
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) statusCounts.put(s.name(), 0L);
        orders.countByStatusGrouped().forEach(r -> statusCounts.put(((OrderStatus) r[0]).name(), ((Number) r[1]).longValue()));
        return new DashboardResponse(orders.totalRevenue(), orders.count(), users.countCustomers(), products.countByActiveTrue(),
                orders.countByStatus(OrderStatus.CONFIRMED) + orders.countByStatus(OrderStatus.PROCESSING),
                products.countByActiveTrueAndStockQuantityLessThanEqual(lowStock),
                monthly(first.atStartOfDay(), LocalDate.now().plusMonths(1).withDayOfMonth(1).atStartOfDay()),
                statusCounts, top(5),
                orders.findTop5ByOrderByCreatedAtDesc().stream().map(orderService::toResponse).toList(),
                users.findTop5ByOrderByCreatedAtDesc().stream().map(com.ecommerce.service.AuthService::toResponse).toList());
    }

    @Transactional(readOnly = true)
    public ReportResponse report(LocalDate from, LocalDate to) {
        if (from == null) from = LocalDate.now().withDayOfMonth(1);
        if (to == null) to = LocalDate.now();
        if (to.isBefore(from)) throw new BadRequestException("'to' must not be before 'from'");
        LocalDateTime f = from.atStartOfDay(), t = to.plusDays(1).atStartOfDay();
        Object[] totals = orders.salesBetween(f, t).get(0);
        return new ReportResponse(from, to, (BigDecimal) totals[0], ((Number) totals[1]).longValue(), monthly(f, t), top(10));
    }

    // ---- customers ----
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> customers(String q, int page, int size) {
        var pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("createdAt").descending());
        String s = q == null ? "" : q.trim();
        var res = users.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(s, s, pr);
        return new PageResponse<>(res.getContent().stream().map(AuthService::toResponse).toList(), res.getNumber(), res.getTotalPages(), res.getTotalElements());
    }

    @Transactional(readOnly = true)
    public UserResponse customer(Long id) { return AuthService.toResponse(users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found"))); }

    @Transactional
    public UserResponse setActive(Long id, boolean active) {
        User u = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        if (u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)) throw new BadRequestException("Admin accounts cannot be deactivated here");
        u.setActive(active);
        return AuthService.toResponse(u);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> admins() { return users.findAdmins().stream().map(AuthService::toResponse).toList(); }

    /** Admin-only: creates a customer, or another admin when admin=true. */
    @Transactional
    public UserResponse createUser(CreateUserRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new BadRequestException("Email is already registered");
        if (users.existsByMobile(r.mobile())) throw new BadRequestException("Mobile number is already registered");
        User u = new User();
        u.setFullName(r.fullName().trim()); u.setEmail(email); u.setMobile(r.mobile()); u.setPassword(encoder.encode(r.password()));
        u.getRoles().add(roles.findByName(RoleName.ROLE_USER).orElseThrow());
        if (r.admin()) u.getRoles().add(roles.findByName(RoleName.ROLE_ADMIN).orElseThrow());
        return AuthService.toResponse(users.save(u));
    }

    // ---- coupons ----
    @Transactional(readOnly = true)
    public List<CouponResponse> coupons() { return coupons.findAll(Sort.by("id").descending()).stream().map(CouponResponse::from).toList(); }

    private void fill(Coupon c, CouponRequest r) {
        c.setCode(r.code().trim().toUpperCase()); c.setDiscountPercent(r.discountPercent()); c.setMinOrderValue(r.minOrderValue());
        c.setExpiryDate(r.expiryDate()); c.setUsageLimit(r.usageLimit()); c.setActive(r.active());
    }

    @Transactional
    public CouponResponse createCoupon(CouponRequest r) {
        if (coupons.findByCodeIgnoreCase(r.code().trim()).isPresent()) throw new BadRequestException("Coupon code already exists");
        Coupon c = new Coupon(); fill(c, r);
        return CouponResponse.from(coupons.save(c));
    }

    @Transactional
    public CouponResponse updateCoupon(Long id, CouponRequest r) {
        Coupon c = coupons.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
        coupons.findByCodeIgnoreCase(r.code().trim()).ifPresent(o -> { if (!o.getId().equals(id)) throw new BadRequestException("Coupon code already exists"); });
        fill(c, r);
        return CouponResponse.from(c);
    }

    @Transactional
    public void deleteCoupon(Long id) {
        if (!coupons.existsById(id)) throw new ResourceNotFoundException("Coupon not found");
        coupons.deleteById(id);
    }
}
