package com.ecommerce.controller;

import com.ecommerce.dto.PaymentDtos.*;
import com.ecommerce.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService payments;
    public PaymentController(PaymentService p) { payments = p; }

    @PostMapping("/create-order") public RazorpayOrderResponse create(@Valid @RequestBody CreatePaymentRequest r) { return payments.createOrder(r.orderId()); }
    @GetMapping("/config") public PaymentConfigResponse config() { return payments.config(); }
    @PostMapping("/sandbox/pay") public PaymentResponse sandboxPay(@Valid @RequestBody SandboxPayRequest r) { return payments.sandboxPay(r); }
    @PostMapping("/cod") public PaymentResponse cod(@Valid @RequestBody CreatePaymentRequest r) { return payments.cashOnDelivery(r.orderId()); }
    @PostMapping("/verify") public PaymentResponse verify(@Valid @RequestBody VerifyPaymentRequest r) { return payments.verify(r); }
    @PostMapping("/failed") public PaymentResponse failed(@Valid @RequestBody PaymentFailedRequest r) { return payments.markFailed(r); }
    @GetMapping public List<PaymentResponse> history() { return payments.myHistory(); }
    @GetMapping("/{id}") public PaymentResponse get(@PathVariable Long id) { return payments.get(id); }

    /** Raw body is required: the HMAC is computed over the exact bytes Razorpay sent. */
    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> webhook(@RequestBody String payload, @RequestHeader(value = "X-Razorpay-Signature", required = false) String sig) {
        payments.handleWebhook(payload, sig);
        return ResponseEntity.ok(Map.of("status", "ok"));
    }

    @PostMapping("/{id}/refund") @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse refund(@PathVariable Long id) { return payments.adminRefund(id); }
}
