package com.ecommerce.dto;

import com.ecommerce.entity.Payment;
import com.ecommerce.enums.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PaymentDtos {
    private PaymentDtos() {}

    public record CreatePaymentRequest(@NotNull Long orderId) {}
    /** keyId is the PUBLIC Razorpay key – the secret never leaves the server. */
    public record RazorpayOrderResponse(Long orderId, String orderNumber, String razorpayOrderId, long amountInPaise,
                                        String currency, String keyId, String customerName, String customerEmail, String customerMobile,
                                        boolean sandbox) {}
    public record VerifyPaymentRequest(@NotBlank String razorpayOrderId, @NotBlank String razorpayPaymentId, @NotBlank String razorpaySignature) {}
    /** Test-mode payment (only accepted while Razorpay keys are not configured). reference = masked card/UPI id/bank, never full card data. */
    public record SandboxPayRequest(@NotBlank String razorpayOrderId, @NotBlank String method, @jakarta.validation.constraints.Size(max = 80) String reference,
                                    boolean success, @jakarta.validation.constraints.Size(max = 200) String reason) {}
    public record PaymentConfigResponse(String mode, boolean codEnabled) {}
    public record PaymentFailedRequest(@NotBlank String razorpayOrderId, String reason) {}

    public record PaymentResponse(Long id, Long orderId, String orderNumber, String razorpayOrderId, String razorpayPaymentId,
                                  PaymentStatus status, BigDecimal amount, String currency, String method, String refundId,
                                  String customerName, LocalDateTime createdAt) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getOrder().getId(), p.getOrder().getOrderNumber(), p.getRazorpayOrderId(),
                    p.getRazorpayPaymentId(), p.getStatus(), p.getAmount(), p.getCurrency(), p.getMethod(), p.getRefundId(),
                    p.getUser().getFullName(), p.getCreatedAt());
        }
    }
}
