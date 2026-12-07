package com.ecommerce.service;

import com.ecommerce.dto.CatalogDtos.PageResponse;
import com.ecommerce.dto.OrderDtos.*;
import com.ecommerce.entity.*;
import com.ecommerce.enums.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private static final List<OrderStatus> FLOW = List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PROCESSING,
            OrderStatus.SHIPPED, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED);
    private static final Map<OrderStatus, OrderStatus> NEXT = Map.of(OrderStatus.CONFIRMED, OrderStatus.PROCESSING,
            OrderStatus.PROCESSING, OrderStatus.SHIPPED, OrderStatus.SHIPPED, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED);

    private final OrderRepository orders; private final CartService cartService; private final AddressRepository addresses;
    private final PricingService pricing; private final PaymentRepository payments; private final PaymentService paymentService;
    private final ProductRepository products; private final ReturnRequestRepository returns; private final CurrentUser currentUser;
    private final OrderEventService events;
    private final SecureRandom random = new SecureRandom();
    @Value("${app.return-window-days}") private int returnWindowDays;

    public OrderService(OrderRepository orders, CartService cartService, AddressRepository addresses, PricingService pricing,
                        PaymentRepository payments, PaymentService paymentService, ProductRepository products,
                        ReturnRequestRepository returns, CurrentUser currentUser, OrderEventService events) {
        this.events = events;
        this.orders = orders; this.cartService = cartService; this.addresses = addresses; this.pricing = pricing; this.payments = payments;
        this.paymentService = paymentService; this.products = products; this.returns = returns; this.currentUser = currentUser;
    }

    public OrderResponse toResponse(Order o) {
        Optional<Payment> lp = payments.findTopByOrderIdOrderByIdDesc(o.getId());
        PaymentStatus ps = lp.map(Payment::getStatus).orElse(null);
        String method = lp.map(Payment::getMethod).orElse(null);
        ReturnStatus rs = returns.findByOrderId(o.getId()).map(ReturnRequest::getStatus).orElse(null);
        return OrderResponse.from(o, ps, rs, method);
    }

    // ---------------- customer ----------------
    /** Creates a PENDING order from the server-side cart. Stock is only deducted after payment is verified. */
    @Transactional
    public OrderResponse place(Long addressId) {
        User u = currentUser.get();
        Cart cart = cartService.getOrCreate(u);
        if (cart.getItems().isEmpty()) throw new BadRequestException("Your cart is empty");
        Address a = addresses.findByIdAndUserId(addressId, u.getId()).orElseThrow(() -> new BadRequestException("Please select a valid delivery address"));

        Order o = new Order();
        o.setUser(u);
        o.setOrderNumber("ORD" + DateTimeFormatter.ofPattern("yyMMddHHmmss").format(LocalDateTime.now()) + String.format("%04d", random.nextInt(10000)));
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem ci : cart.getItems()) {
            Product p = ci.getProduct();
            if (!p.isActive() || p.getStockQuantity() < ci.getQuantity())
                throw new BadRequestException("\"" + p.getName() + "\" is unavailable in the requested quantity. Please update your cart.");
            OrderItem oi = new OrderItem();
            oi.setOrder(o); oi.setProduct(p); oi.setProductName(p.getName());
            oi.setProductImage(p.getImages().isEmpty() ? null : p.getImages().get(0).getUrl());
            oi.setUnitPrice(p.getFinalPrice()); oi.setQuantity(ci.getQuantity());
            oi.setLineTotal(p.getFinalPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            subtotal = subtotal.add(oi.getLineTotal());
            o.getItems().add(oi);
        }
        PricingService.Totals t = pricing.calculate(subtotal, cart.getCouponCode(), true);
        o.setSubtotal(t.subtotal()); o.setDiscountAmount(t.discount()); o.setShippingAmount(t.shipping()); o.setTotalAmount(t.total()); o.setCouponCode(t.couponCode());
        o.setShipName(a.getFullName()); o.setShipMobile(a.getMobile()); o.setShipAddress(a.getHouseNumber() + ", " + a.getStreet());
        o.setShipCity(a.getCity()); o.setShipState(a.getState()); o.setShipPinCode(a.getPinCode()); o.setShipCountry(a.getCountry());
        Order saved = orders.save(o);
        events.record(saved, OrderStatus.PENDING, "Order placed - awaiting payment");
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders() { return orders.findByUserIdOrderByCreatedAtDesc(currentUser.get().getId()).stream().map(this::toResponse).toList(); }

    private Order owned(Long id) { return orders.findByIdAndUserId(id, currentUser.get().getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found")); }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) { return toResponse(owned(id)); }

    @Transactional(readOnly = true)
    public TrackResponse track(Long id) { return buildTrack(owned(id)); }

    @Transactional(readOnly = true)
    public TrackResponse adminTrack(Long id) { return buildTrack(orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"))); }

    /** Timeline steps (with the time/note of the latest event for each step) plus the full event history, newest first. */
    private TrackResponse buildTrack(Order o) {
        List<OrderEvent> evs = events.forOrder(o.getId());
        Map<OrderStatus, OrderEvent> latest = new EnumMap<>(OrderStatus.class);
        for (OrderEvent e : evs) latest.put(e.getStatus(), e);
        List<TrackStep> steps = new ArrayList<>();
        int cur = FLOW.indexOf(o.getStatus());
        if (cur >= 0) {
            for (int i = 0; i < FLOW.size(); i++) {
                OrderEvent e = latest.get(FLOW.get(i));
                steps.add(new TrackStep(FLOW.get(i).name(), i <= cur, i == cur, e == null ? null : e.getCreatedAt(), e == null ? null : e.getNote()));
            }
        } else {
            OrderEvent placed = latest.get(OrderStatus.PENDING); OrderEvent last = latest.get(o.getStatus());
            steps.add(new TrackStep(OrderStatus.PENDING.name(), true, false, placed == null ? null : placed.getCreatedAt(), placed == null ? null : placed.getNote()));
            steps.add(new TrackStep(o.getStatus().name(), true, true, last == null ? null : last.getCreatedAt(), last == null ? null : last.getNote()));
        }
        List<TrackEvent> history = new ArrayList<>();
        for (int i = evs.size() - 1; i >= 0; i--) history.add(new TrackEvent(evs.get(i).getStatus().name(), evs.get(i).getNote(), evs.get(i).getCreatedAt()));
        return new TrackResponse(o.getOrderNumber(), o.getStatus(), steps, o.getUpdatedAt(), o.getCourier(), o.getTrackingNumber(), history);
    }

    @Transactional
    public OrderResponse cancel(Long id) { return toResponse(doCancel(owned(id), "Cancelled by customer")); }

    /** Shared by customer and admin. Paid orders are restocked and refunded. */
    private Order doCancel(Order o, String note) {
        if (o.getStatus() != OrderStatus.PENDING && o.getStatus() != OrderStatus.CONFIRMED && o.getStatus() != OrderStatus.PROCESSING)
            throw new BadRequestException("This order can no longer be cancelled");
        if (o.getStatus() != OrderStatus.PENDING) { restock(o); paymentService.refundForOrder(o); }
        payments.findTopByOrderIdOrderByIdDesc(o.getId())
                .filter(pay -> "cod".equalsIgnoreCase(pay.getMethod()) && pay.getStatus() == PaymentStatus.CREATED)
                .ifPresent(pay -> { pay.setStatus(PaymentStatus.FAILED); pay.setFailureReason("Order cancelled before delivery"); });
        o.setStatus(OrderStatus.CANCELLED);
        events.record(o, OrderStatus.CANCELLED, note);
        return o;
    }

    private void restock(Order o) {
        Set<Long> ids = o.getItems().stream().map(i -> i.getProduct().getId()).collect(Collectors.toSet());
        Map<Long, Product> locked = products.lockAllByIdIn(ids).stream().collect(Collectors.toMap(Product::getId, p -> p));
        for (OrderItem i : o.getItems()) {
            Product p = locked.get(i.getProduct().getId());
            p.setStockQuantity(p.getStockQuantity() + i.getQuantity());
            p.setSoldCount(Math.max(0, p.getSoldCount() - i.getQuantity()));
        }
    }

    @Transactional
    public OrderResponse requestReturn(Long id, String reason) {
        Order o = owned(id);
        if (o.getStatus() != OrderStatus.DELIVERED) throw new BadRequestException("Only delivered orders can be returned");
        if (ChronoUnit.DAYS.between(o.getUpdatedAt(), LocalDateTime.now()) > returnWindowDays)
            throw new BadRequestException("Return window of " + returnWindowDays + " days has passed");
        if (returns.findByOrderId(id).isPresent()) throw new BadRequestException("A return has already been requested");
        ReturnRequest r = new ReturnRequest();
        r.setOrder(o); r.setUser(o.getUser()); r.setReason(reason.trim());
        returns.save(r);
        events.record(o, OrderStatus.DELIVERED, "Return requested: " + r.getReason());
        return toResponse(o);
    }

    @Transactional(readOnly = true)
    public String invoiceHtml(Long id) {
        Order o = owned(id);
        if (o.getStatus() == OrderStatus.PENDING) throw new BadRequestException("Invoice is available after payment");
        StringBuilder rows = new StringBuilder();
        for (OrderItem i : o.getItems())
            rows.append("<tr><td>").append(HtmlUtils.htmlEscape(i.getProductName())).append("</td><td>").append(i.getQuantity())
                .append("</td><td>₹").append(i.getUnitPrice()).append("</td><td>₹").append(i.getLineTotal()).append("</td></tr>");
        return "<!doctype html><html><head><meta charset='utf-8'><title>Invoice " + o.getOrderNumber() + "</title><style>"
            + "body{font-family:Arial,sans-serif;color:#0F172A;max-width:760px;margin:30px auto}h1{color:#172554}"
            + "table{width:100%;border-collapse:collapse}th,td{border-bottom:1px solid #E2E8F0;padding:8px;text-align:left}th{background:#F8FAFC}"
            + ".r{text-align:right}</style></head><body><h1>Tax Invoice</h1><p><b>Order:</b> " + o.getOrderNumber()
            + "<br><b>Date:</b> " + o.getCreatedAt().toLocalDate() + "<br><b>Bill to:</b> " + HtmlUtils.htmlEscape(o.getShipName()) + ", "
            + HtmlUtils.htmlEscape(o.getShipAddress() + ", " + o.getShipCity() + ", " + o.getShipState() + " " + o.getShipPinCode()) + "</p>"
            + "<table><tr><th>Item</th><th>Qty</th><th>Price</th><th>Total</th></tr>" + rows + "</table>"
            + "<p class='r'>Subtotal: ₹" + o.getSubtotal() + "<br>Discount: -₹" + o.getDiscountAmount() + "<br>Shipping: ₹" + o.getShippingAmount()
            + "<br><b>Total paid: ₹" + o.getTotalAmount() + "</b></p><p><small>Print this page (Ctrl+P) to save as PDF.</small></p></body></html>";
    }

    // ---------------- admin ----------------
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> adminList(OrderStatus status, int page, int size) {
        var pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("createdAt").descending());
        var res = status == null ? orders.findAll(pr) : orders.findByStatus(status, pr);
        return new PageResponse<>(res.getContent().stream().map(this::toResponse).toList(), res.getNumber(), res.getTotalPages(), res.getTotalElements());
    }

    @Transactional(readOnly = true)
    public OrderResponse adminGet(Long id) { return toResponse(orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"))); }

    private static boolean filled(String s) { return s != null && !s.isBlank(); }

    private static String defaultNote(OrderStatus s) {
        return switch (s) {
            case CONFIRMED -> "Order confirmed";
            case PROCESSING -> "Seller is packing your order";
            case SHIPPED -> "Shipped - on its way";
            case OUT_FOR_DELIVERY -> "Out for delivery";
            case DELIVERED -> "Delivered";
            default -> s.name();
        };
    }

    /**
     * Admin tracking update. Moves the order forward (steps may be skipped, never backwards) or, with the same status plus a note /
     * courier / tracking number, posts a tracking update without changing the status. CANCELLED cancels (and refunds when paid).
     */
    @Transactional
    public OrderResponse adminUpdateStatus(Long id, StatusRequest r) {
        Order o = orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        OrderStatus target = r.status();
        String note = filled(r.note()) ? r.note().trim() : "";
        if (target == OrderStatus.CANCELLED) return toResponse(doCancel(o, note.isEmpty() ? "Cancelled by the store" : note));

        int cur = FLOW.indexOf(o.getStatus()), to = FLOW.indexOf(target);
        if (o.getStatus() == OrderStatus.PENDING) throw new BadRequestException("This order is still awaiting payment");
        if (cur < 1) throw new BadRequestException("This order is " + o.getStatus().name().toLowerCase() + " and can no longer be tracked");
        if (to < 1) throw new BadRequestException("Invalid status: " + target);
        boolean details = !note.isEmpty() || filled(r.courier()) || filled(r.trackingNumber());
        if (to < cur || (to == cur && !details)) throw new BadRequestException("Choose a later status, or add a note to post a tracking update");

        if (filled(r.courier())) o.setCourier(r.courier().trim());
        if (filled(r.trackingNumber())) o.setTrackingNumber(r.trackingNumber().trim());
        o.setStatus(target);
        if (target == OrderStatus.DELIVERED) {   // cash on delivery: the courier has now collected the money
            payments.findTopByOrderIdOrderByIdDesc(o.getId())
                    .filter(pay -> "cod".equalsIgnoreCase(pay.getMethod()) && pay.getStatus() == PaymentStatus.CREATED)
                    .ifPresent(pay -> pay.setStatus(PaymentStatus.PAID));
        }
        events.record(o, target, note.isEmpty() ? defaultNote(target) : note);
        return toResponse(o);
    }

    @Transactional(readOnly = true)
    public List<ReturnResponse> adminReturns() { return returns.findAllByOrderByCreatedAtDesc().stream().map(ReturnResponse::from).toList(); }

    @Transactional
    public ReturnResponse adminDecideReturn(Long returnId, ReturnStatus decision) {
        ReturnRequest r = returns.findById(returnId).orElseThrow(() -> new ResourceNotFoundException("Return not found"));
        if (r.getStatus() == ReturnStatus.REJECTED || r.getStatus() == ReturnStatus.REFUNDED) throw new BadRequestException("Return already closed");
        if (decision == ReturnStatus.REQUESTED) throw new BadRequestException("Invalid decision");
        if (decision == ReturnStatus.REFUNDED) {
            Order o = r.getOrder();
            restock(o); paymentService.refundForOrder(o); o.setStatus(OrderStatus.RETURNED);
            events.record(o, OrderStatus.RETURNED, "Return received - refund processed");
        } else {
            events.record(r.getOrder(), OrderStatus.DELIVERED, decision == ReturnStatus.APPROVED ? "Return approved" : "Return request rejected");
        }
        r.setStatus(decision);
        return ReturnResponse.from(r);
    }
}
