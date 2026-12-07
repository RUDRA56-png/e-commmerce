package com.ecommerce.service;

import com.ecommerce.dto.CatalogDtos.PageResponse;
import com.ecommerce.dto.PaymentDtos.*;
import com.ecommerce.entity.*;
import com.ecommerce.enums.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.security.CurrentUser;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Razorpay flow. Every amount is read from our DB, signatures are verified server-side,
 * and confirmation is idempotent (row lock on the payment) so duplicate verify/webhook calls are harmless.
 */
@Service
public class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments; private final OrderRepository orders; private final ProductRepository products;
    private final CouponRepository coupons; private final CartService cartService; private final CurrentUser currentUser;
    private final ObjectProvider<RazorpayClient> clientProvider;
    private final OrderEventService events;
    @Value("${razorpay.key-id:}") private String keyId;
    @Value("${razorpay.key-secret:}") private String keySecret;
    @Value("${razorpay.webhook-secret:}") private String webhookSecret;
    /** auto = test (sandbox) mode while Razorpay keys are missing, live Razorpay once both keys are set; true/false force it. */
    @Value("${payment.sandbox:auto}") private String sandboxSetting;

    public PaymentService(PaymentRepository payments, OrderRepository orders, ProductRepository products, CouponRepository coupons,
                          CartService cartService, CurrentUser currentUser, ObjectProvider<RazorpayClient> clientProvider, OrderEventService events) {
        this.payments = payments; this.orders = orders; this.products = products; this.coupons = coupons;
        this.cartService = cartService; this.currentUser = currentUser; this.clientProvider = clientProvider; this.events = events;
    }

    private String keyId() { return keyId.strip(); }
    private String keySecret() { return keySecret.strip(); }
    private String webhookSecret() { return webhookSecret.strip(); }

    public boolean isSandbox() {
        String s = sandboxSetting.strip().toLowerCase();
        if (s.equals("true")) return true;
        if (s.equals("false")) return false;
        return keyId().isBlank() || keySecret().isBlank();
    }

    public PaymentConfigResponse config() { return new PaymentConfigResponse(isSandbox() ? "sandbox" : "razorpay", true); }

    @jakarta.annotation.PostConstruct
    void announceMode() {
        if (isSandbox()) log.warn("PAYMENT MODE: SANDBOX - UPI/card/net banking are simulated (no real money). Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET for live Razorpay.");
        else log.info("PAYMENT MODE: Razorpay ({})", keyId().startsWith("rzp_test_") ? "test keys" : "live keys");
    }

    private RazorpayClient client() { return clientProvider.getObject(); }
    private static long paise(BigDecimal rupees) { return rupees.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact(); }

    // ---------- 1. create Razorpay order ----------
    @Transactional
    public RazorpayOrderResponse createOrder(Long orderId) {
        User u = currentUser.get();
        Order o = orders.findByIdAndUserId(orderId, u.getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (o.getStatus() != OrderStatus.PENDING) throw new BadRequestException("Order is not awaiting payment");
        Optional<Payment> last = payments.findTopByOrderIdOrderByIdDesc(orderId);
        if (last.isPresent() && last.get().getStatus() == PaymentStatus.PAID) throw new BadRequestException("Order is already paid");

        assertStillAvailable(o);

        if (isSandbox()) {
            String sid;
            if (last.isPresent() && last.get().getStatus() == PaymentStatus.CREATED && last.get().getRazorpayOrderId().startsWith("sbx_")) {
                sid = last.get().getRazorpayOrderId();
            } else {
                sid = "sbx_" + o.getOrderNumber() + "_" + System.currentTimeMillis();
                Payment sp = new Payment();
                sp.setOrder(o); sp.setUser(u); sp.setRazorpayOrderId(sid); sp.setAmount(o.getTotalAmount());
                payments.save(sp);
            }
            return new RazorpayOrderResponse(o.getId(), o.getOrderNumber(), sid, paise(o.getTotalAmount()), "INR", "",
                    u.getFullName(), u.getEmail(), u.getMobile(), true);
        }

        String rzpOrderId;
        if (last.isPresent() && last.get().getStatus() == PaymentStatus.CREATED
                && !last.get().getRazorpayOrderId().startsWith("sbx_") && !last.get().getRazorpayOrderId().startsWith("cod_")) {
            rzpOrderId = last.get().getRazorpayOrderId();           // reuse -> no duplicate gateway orders
        } else {
            try {
                JSONObject req = new JSONObject();
                req.put("amount", paise(o.getTotalAmount())); req.put("currency", "INR"); req.put("receipt", o.getOrderNumber());
                com.razorpay.Order ro = client().orders.create(req);
                rzpOrderId = ro.get("id").toString();
            } catch (IllegalStateException e) {
                log.error("Razorpay is not configured", e);
                throw new BadRequestException("Online payments are not set up yet. Please choose Cash on delivery or contact the store.");
            } catch (RazorpayException e) {
                log.error("Razorpay order creation failed (check RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET)", e);
                throw new BadRequestException("The payment gateway rejected the request. Please try again or choose another method.");
            }
            Payment p = new Payment();
            p.setOrder(o); p.setUser(u); p.setRazorpayOrderId(rzpOrderId); p.setAmount(o.getTotalAmount());
            payments.save(p);
        }
        return new RazorpayOrderResponse(o.getId(), o.getOrderNumber(), rzpOrderId, paise(o.getTotalAmount()), "INR", keyId(),
                u.getFullName(), u.getEmail(), u.getMobile(), false);
    }

    /** Confirms the order and reserves stock. Cash is collected on delivery, so nothing is charged now. */
    @Transactional
    public PaymentResponse cashOnDelivery(Long orderId) {
        User u = currentUser.get();
        Order o = orders.findByIdAndUserId(orderId, u.getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (o.getStatus() != OrderStatus.PENDING) throw new BadRequestException("This order is no longer awaiting payment");
        Optional<Payment> last = payments.findTopByOrderIdOrderByIdDesc(orderId);
        if (last.isPresent() && last.get().getStatus() == PaymentStatus.PAID) throw new BadRequestException("Order is already paid");
        assertStillAvailable(o);

        Payment p = new Payment();
        p.setOrder(o); p.setUser(u);
        p.setRazorpayOrderId("cod_" + o.getOrderNumber() + "_" + System.currentTimeMillis());
        p.setAmount(o.getTotalAmount()); p.setMethod("cod"); p.setStatus(PaymentStatus.CREATED);
        payments.save(p);
        if (!reserveStock(o, "Order confirmed - pay cash on delivery")) {
            p.setStatus(PaymentStatus.FAILED);
            p.setFailureReason("An item sold out before the order could be confirmed");
            throw new BadRequestException("An item just sold out. Please review your cart and try again.");
        }
        return PaymentResponse.from(p);
    }

    private void assertStillAvailable(Order o) {
        for (OrderItem i : o.getItems()) {
            Product product = i.getProduct();
            if (!product.isActive() || product.getStockQuantity() < i.getQuantity())
                throw new BadRequestException("\"" + i.getProductName() + "\" is no longer available in the requested quantity");
            if (product.getFinalPrice().compareTo(i.getUnitPrice()) != 0)
                throw new BadRequestException("Price of \"" + i.getProductName() + "\" has changed. Please review your cart and place the order again.");
        }
    }

    /** Deducts stock, confirms the order and clears those items from the cart. Returns false when stock is gone. */
    private boolean reserveStock(Order o, String eventNote) {
        if (o.getStatus() != OrderStatus.PENDING) return false;
        Set<Long> ids = o.getItems().stream().map(i -> i.getProduct().getId()).collect(Collectors.toSet());
        Map<Long, Product> locked = products.lockAllByIdIn(ids).stream().collect(Collectors.toMap(Product::getId, x -> x));
        for (OrderItem i : o.getItems()) {
            Product pr = locked.get(i.getProduct().getId());
            if (pr == null || !pr.isActive() || pr.getStockQuantity() < i.getQuantity()) {
                o.setStatus(OrderStatus.CANCELLED);
                return false;
            }
        }
        for (OrderItem i : o.getItems()) {
            Product pr = locked.get(i.getProduct().getId());
            pr.setStockQuantity(pr.getStockQuantity() - i.getQuantity());
            pr.setSoldCount(pr.getSoldCount() + i.getQuantity());
        }
        if (o.getCouponCode() != null) coupons.lockByCode(o.getCouponCode()).ifPresent(c -> c.setUsedCount(c.getUsedCount() + 1));
        o.setStatus(OrderStatus.CONFIRMED);
        events.record(o, OrderStatus.CONFIRMED, eventNote);
        cartService.clearPurchased(o.getUser(), ids);
        return true;
    }

    // ---------- 2. verify after checkout ----------
    @Transactional(noRollbackFor = BadRequestException.class)
    public PaymentResponse verify(VerifyPaymentRequest r) {
        User u = currentUser.get();
        Payment p = payments.lockByRazorpayOrderId(r.razorpayOrderId()).orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (!p.getUser().getId().equals(u.getId())) throw new ResourceNotFoundException("Payment not found");
        if (p.getStatus() == PaymentStatus.PAID || p.getStatus() == PaymentStatus.REFUNDED) return PaymentResponse.from(p);   // idempotent

        boolean valid;
        try {
            JSONObject o = new JSONObject();
            o.put("razorpay_order_id", r.razorpayOrderId()); o.put("razorpay_payment_id", r.razorpayPaymentId()); o.put("razorpay_signature", r.razorpaySignature());
            valid = Utils.verifyPaymentSignature(o, keySecret());
        } catch (RazorpayException e) { valid = false; }
        if (!valid) {
            p.setStatus(PaymentStatus.FAILED); p.setFailureReason("Signature verification failed");
            throw new BadRequestException("Payment verification failed");
        }

        String method;
        try {
            var rp = client().payments.fetch(r.razorpayPaymentId());
            if (!r.razorpayOrderId().equals(rp.get("order_id").toString())) throw new BadRequestException("Payment does not belong to this order");
            if (((Number) rp.get("amount")).longValue() != paise(p.getAmount())) throw new BadRequestException("Payment amount mismatch");
            String status = rp.get("status").toString();
            method = rp.has("method") ? rp.get("method").toString() : null;
            if ("authorized".equals(status)) {
                JSONObject cap = new JSONObject(); cap.put("amount", paise(p.getAmount())); cap.put("currency", "INR");
                client().payments.capture(r.razorpayPaymentId(), cap);
                status = "captured";
            }
            if ("failed".equals(status)) { p.setStatus(PaymentStatus.FAILED); p.setFailureReason("Gateway reported failure"); throw new BadRequestException("Payment failed"); }
            if (!"captured".equals(status)) throw new BadRequestException("Payment is pending. We will confirm your order once it completes.");
        } catch (RazorpayException e) {
            log.error("Razorpay fetch/capture failed", e);
            throw new BadRequestException("Could not confirm payment status. If money was deducted, your order will be confirmed automatically.");
        }
        confirm(p, r.razorpayPaymentId(), r.razorpaySignature(), method);
        return PaymentResponse.from(p);
    }

    // ---------- 2b. test-mode payment (UPI / card / net banking simulation) ----------
    /**
     * Only works while Razorpay keys are not configured. No card number, CVV, UPI PIN or bank password ever reaches the server;
     * the browser only reports the instrument type, a masked reference and whether the simulated payment succeeded.
     */
    @Transactional(noRollbackFor = BadRequestException.class)
    public PaymentResponse sandboxPay(SandboxPayRequest r) {
        if (!isSandbox()) throw new BadRequestException("Test payments are disabled because live Razorpay keys are configured.");
        String method = r.method().strip().toLowerCase();
        if (!Set.of("upi", "card", "netbanking").contains(method)) throw new BadRequestException("Unsupported payment method");
        Payment p = payments.lockByRazorpayOrderId(r.razorpayOrderId()).orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (!p.getUser().getId().equals(currentUser.get().getId()) || !p.getRazorpayOrderId().startsWith("sbx_")) throw new ResourceNotFoundException("Payment not found");
        if (p.getStatus() == PaymentStatus.PAID || p.getStatus() == PaymentStatus.REFUNDED) return PaymentResponse.from(p);   // idempotent

        p.setMethod(method);
        if (!r.success()) {
            p.setStatus(PaymentStatus.FAILED);
            p.setFailureReason(r.reason() == null || r.reason().isBlank() ? "Payment declined (test mode)" : r.reason());
            throw new BadRequestException(p.getFailureReason());
        }
        confirm(p, "pay_sbx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14), "sandbox", method);
        return PaymentResponse.from(p);
    }

    // ---------- 3. record failure reported by checkout.js ----------
    @Transactional
    public PaymentResponse markFailed(PaymentFailedRequest r) {
        Payment p = payments.lockByRazorpayOrderId(r.razorpayOrderId()).orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (!p.getUser().getId().equals(currentUser.get().getId())) throw new ResourceNotFoundException("Payment not found");
        if (p.getStatus() == PaymentStatus.CREATED) {
            p.setStatus(PaymentStatus.FAILED);
            p.setFailureReason(r.reason() == null ? "Payment failed or cancelled" : r.reason().substring(0, Math.min(400, r.reason().length())));
        }
        return PaymentResponse.from(p);
    }

    // ---------- 4. webhook (source of truth when the browser closes early) ----------
    @Transactional
    public void handleWebhook(String payload, String signature) {
        boolean ok = false;
        try { ok = signature != null && !webhookSecret().isBlank() && Utils.verifyWebhookSignature(payload, signature, webhookSecret()); }
        catch (RazorpayException ignored) { }
        if (!ok) throw new BadRequestException("Invalid webhook signature");

        JSONObject json = new JSONObject(payload);
        String event = json.optString("event");
        JSONObject pay = json.optJSONObject("payload") == null ? null : json.getJSONObject("payload").optJSONObject("payment");
        if (pay == null || pay.optJSONObject("entity") == null) return;
        JSONObject e = pay.getJSONObject("entity");
        String rzpOrderId = e.optString("order_id", null);
        if (rzpOrderId == null) return;
        Optional<Payment> op = payments.lockByRazorpayOrderId(rzpOrderId);
        if (op.isEmpty()) return;
        Payment p = op.get();

        switch (event) {
            case "payment.captured", "order.paid" -> {
                if (p.getStatus() == PaymentStatus.CREATED || p.getStatus() == PaymentStatus.FAILED) {   // duplicate deliveries are no-ops
                    if (e.optLong("amount") != paise(p.getAmount())) { log.warn("Webhook amount mismatch for {}", rzpOrderId); return; }
                    confirm(p, e.optString("id"), null, e.optString("method", null));
                }
            }
            case "payment.failed" -> {
                if (p.getStatus() == PaymentStatus.CREATED) { p.setStatus(PaymentStatus.FAILED); p.setFailureReason(e.optString("error_description", "Payment failed")); }
            }
            default -> { }
        }
    }

    /** Caller must hold the payment row lock. Safe to call repeatedly. */
    private void confirm(Payment p, String paymentId, String signature, String method) {
        if (p.getStatus() == PaymentStatus.PAID || p.getStatus() == PaymentStatus.REFUNDED) return;
        Order o = p.getOrder();
        p.setRazorpayPaymentId(paymentId); p.setRazorpaySignature(signature); p.setMethod(method); p.setFailureReason(null);
        p.setStatus(PaymentStatus.PAID);

        if (o.getStatus() != OrderStatus.PENDING) { refundPayment(p); return; }   // e.g. order cancelled while payment was in flight
        String how = method == null || method.isBlank() ? "online" : method.equalsIgnoreCase("netbanking") ? "net banking" : method.toUpperCase();
        if (!reserveStock(o, "Payment received via " + how + " - order confirmed")) refundPayment(p);
    }

    // ---------- refunds ----------
    /** Full refund of a PAID payment through Razorpay. */
    public void refundPayment(Payment p) {
        if (p.getStatus() != PaymentStatus.PAID) return;
        if ("cod".equalsIgnoreCase(p.getMethod())) {
            p.setStatus(PaymentStatus.REFUNDED);
            p.setRefundId("cod-waived");
            return;
        }
        if (p.getRazorpayOrderId() != null && p.getRazorpayOrderId().startsWith("sbx_")) {   // test-mode payment: nothing to refund at a gateway
            p.setStatus(PaymentStatus.REFUNDED);
            p.setRefundId("sbx_refund_" + p.getId());
            return;
        }
        try {
            JSONObject req = new JSONObject(); req.put("amount", paise(p.getAmount()));
            p.setRefundId(client().payments.refund(p.getRazorpayPaymentId(), req).get("id").toString());
            p.setStatus(PaymentStatus.REFUNDED);
        } catch (RazorpayException | IllegalStateException e) {
            log.error("Refund failed for payment {}", p.getId(), e);
            throw new BadRequestException("Refund could not be processed right now. Please try again.");
        }
    }

    @Transactional
    public void refundForOrder(Order o) {
        payments.findTopByOrderIdAndStatusOrderByIdDesc(o.getId(), PaymentStatus.PAID).ifPresent(this::refundPayment);
    }

    @Transactional
    public PaymentResponse adminRefund(Long id) {
        Payment p = payments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (p.getStatus() != PaymentStatus.PAID) throw new BadRequestException("Only paid payments can be refunded");
        if (p.getOrder().getStatus() != OrderStatus.CANCELLED && p.getOrder().getStatus() != OrderStatus.RETURNED)
            throw new BadRequestException("Only payments of cancelled or returned orders can be refunded");
        refundPayment(p);
        return PaymentResponse.from(p);
    }

    // ---------- queries ----------
    @Transactional(readOnly = true)
    public PaymentResponse get(Long id) {
        User u = currentUser.get();
        Payment p = payments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        boolean admin = u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
        if (!admin && !p.getUser().getId().equals(u.getId())) throw new ResourceNotFoundException("Payment not found");
        return PaymentResponse.from(p);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> myHistory() { return payments.findByUserIdOrderByCreatedAtDesc(currentUser.get().getId()).stream().map(PaymentResponse::from).toList(); }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> adminList(PaymentStatus status, int page, int size) {
        var pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("createdAt").descending());
        var res = status == null ? payments.findAll(pr) : payments.findByStatus(status, pr);
        return new PageResponse<>(res.getContent().stream().map(PaymentResponse::from).toList(), res.getNumber(), res.getTotalPages(), res.getTotalElements());
    }
}
