package com.ecommerce.controller;

import com.ecommerce.dto.AdminDtos.*;
import com.ecommerce.dto.AuthDtos.UserResponse;
import com.ecommerce.dto.CatalogDtos.*;
import com.ecommerce.dto.OrderDtos.*;
import com.ecommerce.dto.PaymentDtos.PaymentResponse;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.enums.PaymentStatus;
import com.ecommerce.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Everything under /api/admin/** is restricted to ROLE_ADMIN in SecurityConfig. */
@RestController @RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin; private final ProductService products; private final OrderService orders; private final PaymentService payments;
    public AdminController(AdminService a, ProductService p, OrderService o, PaymentService pay) { admin = a; products = p; orders = o; payments = pay; }

    @GetMapping("/dashboard") public DashboardResponse dashboard() { return admin.dashboard(); }
    @GetMapping("/reports") public ReportResponse reports(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) { return admin.report(from, to); }

    // products & inventory
    @GetMapping("/products") public PageResponse<ProductResponse> products(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return products.list(q, null, null, null, "newest", null, true, page, size); }
    @GetMapping("/products/{id}") public ProductResponse product(@PathVariable Long id) { return products.get(id, true); }
    @PostMapping("/products") public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(products.create(r)); }
    @PutMapping("/products/{id}") public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest r) { return products.update(id, r); }
    /** Returns {"result":"DELETED"} (permanent) or {"result":"DEACTIVATED"} (product has past orders). */
    @DeleteMapping("/products/{id}") public Map<String, String> delete(@PathVariable Long id) { return Map.of("result", products.delete(id) ? "DELETED" : "DEACTIVATED"); }
    @PutMapping("/products/{id}/restore") public ProductResponse restore(@PathVariable Long id) { return products.restore(id); }
    @PutMapping("/products/{id}/stock") public ProductResponse stock(@PathVariable Long id, @Valid @RequestBody StockRequest r) { return products.setStock(id, r.stockQuantity()); }
    @GetMapping("/inventory/low-stock") public List<ProductResponse> lowStock() { return products.lowStock(); }
    @PostMapping(value = "/products/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductResponse upload(@PathVariable Long id, @RequestParam("files") List<MultipartFile> files) { return products.addImages(id, files); }
    @DeleteMapping("/products/{id}/images/{imageId}") public ProductResponse deleteImage(@PathVariable Long id, @PathVariable Long imageId) { return products.deleteImage(id, imageId); }

    // orders & returns
    @GetMapping("/orders") public PageResponse<OrderResponse> orders(@RequestParam(required = false) OrderStatus status, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return orders.adminList(status, page, size); }
    @GetMapping("/orders/{id}") public OrderResponse order(@PathVariable Long id) { return orders.adminGet(id); }
    @PutMapping("/orders/{id}/status") public OrderResponse status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) { return orders.adminUpdateStatus(id, r); }
    @GetMapping("/orders/{id}/track") public TrackResponse adminTrack(@PathVariable Long id) { return orders.adminTrack(id); }
    @GetMapping("/returns") public List<ReturnResponse> returns() { return orders.adminReturns(); }
    @PutMapping("/returns/{id}") public ReturnResponse decide(@PathVariable Long id, @Valid @RequestBody ReturnDecisionRequest r) { return orders.adminDecideReturn(id, r.status()); }

    // customers
    @GetMapping("/customers") public PageResponse<UserResponse> customers(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return admin.customers(q, page, size); }
    @GetMapping("/customers/{id}") public UserResponse customer(@PathVariable Long id) { return admin.customer(id); }
    @PutMapping("/customers/{id}/active") public UserResponse active(@PathVariable Long id, @RequestBody Map<String, Boolean> body) { return admin.setActive(id, Boolean.TRUE.equals(body.get("active"))); }

    // payments
    @GetMapping("/payments") public PageResponse<PaymentResponse> payments(@RequestParam(required = false) PaymentStatus status, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return payments.adminList(status, page, size); }

    // coupons
    @GetMapping("/coupons") public List<CouponResponse> coupons() { return admin.coupons(); }
    @PostMapping("/coupons") public ResponseEntity<CouponResponse> createCoupon(@Valid @RequestBody CouponRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(admin.createCoupon(r)); }
    @PutMapping("/coupons/{id}") public CouponResponse updateCoupon(@PathVariable Long id, @Valid @RequestBody CouponRequest r) { return admin.updateCoupon(id, r); }
    @DeleteMapping("/coupons/{id}") public ResponseEntity<Void> deleteCoupon(@PathVariable Long id) { admin.deleteCoupon(id); return ResponseEntity.noContent().build(); }
}
