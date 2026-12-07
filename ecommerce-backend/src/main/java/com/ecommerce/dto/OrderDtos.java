package com.ecommerce.dto;

import com.ecommerce.entity.*;
import com.ecommerce.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record PlaceOrderRequest(@NotNull Long addressId) {}
    public record ReturnRequestDto(@NotBlank @Size(max = 500) String reason) {}
    /** Admin tracking update. note/courier/trackingNumber are optional; with the same status they post a tracking update only. */
    public record StatusRequest(@NotNull OrderStatus status, @Size(max = 300) String note, @Size(max = 80) String courier, @Size(max = 80) String trackingNumber) {}
    public record ReturnDecisionRequest(@NotNull ReturnStatus status) {}

    public record OrderItemResponse(Long productId, String name, String image, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}

    public record OrderResponse(Long id, String orderNumber, OrderStatus status, PaymentStatus paymentStatus,
                                BigDecimal subtotal, BigDecimal discount, BigDecimal shipping, BigDecimal total, String couponCode,
                                String shipName, String shipMobile, String shipAddress, String shipCity, String shipState,
                                String shipPinCode, String shipCountry, String customerName, String customerEmail,
                                List<OrderItemResponse> items, LocalDateTime createdAt, LocalDateTime updatedAt, String returnStatus,
                                String paymentMethod, String courier, String trackingNumber) {
        public static OrderResponse from(Order o, PaymentStatus ps, ReturnStatus rs, String paymentMethod) {
            return new OrderResponse(o.getId(), o.getOrderNumber(), o.getStatus(), ps, o.getSubtotal(), o.getDiscountAmount(),
                    o.getShippingAmount(), o.getTotalAmount(), o.getCouponCode(), o.getShipName(), o.getShipMobile(), o.getShipAddress(),
                    o.getShipCity(), o.getShipState(), o.getShipPinCode(), o.getShipCountry(), o.getUser().getFullName(), o.getUser().getEmail(),
                    o.getItems().stream().map(i -> new OrderItemResponse(i.getProduct().getId(), i.getProductName(), i.getProductImage(),
                            i.getUnitPrice(), i.getQuantity(), i.getLineTotal())).toList(),
                    o.getCreatedAt(), o.getUpdatedAt(), rs == null ? null : rs.name(), paymentMethod, o.getCourier(), o.getTrackingNumber());
        }
    }

    public record TrackStep(String status, boolean completed, boolean current, LocalDateTime time, String note) {}
    public record TrackEvent(String status, String note, LocalDateTime time) {}
    public record TrackResponse(String orderNumber, OrderStatus status, List<TrackStep> steps, LocalDateTime lastUpdated,
                                String courier, String trackingNumber, List<TrackEvent> events) {}

    public record ReturnResponse(Long id, Long orderId, String orderNumber, String customerName, String reason, ReturnStatus status, LocalDateTime createdAt) {
        public static ReturnResponse from(ReturnRequest r) {
            return new ReturnResponse(r.getId(), r.getOrder().getId(), r.getOrder().getOrderNumber(), r.getUser().getFullName(),
                    r.getReason(), r.getStatus(), r.getCreatedAt());
        }
    }
}
