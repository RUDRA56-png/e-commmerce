package com.ecommerce.service;

import com.ecommerce.entity.Coupon;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.repository.CouponRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Single source of truth for all price maths. The frontend never sends amounts. */
@Service
public class PricingService {
    public record Totals(BigDecimal subtotal, BigDecimal discount, BigDecimal shipping, BigDecimal total, String couponCode) {}

    private final CouponRepository coupons;
    @Value("${app.shipping.free-threshold}") private BigDecimal freeThreshold;
    @Value("${app.shipping.charge}") private BigDecimal shippingCharge;

    public PricingService(CouponRepository coupons) { this.coupons = coupons; }

    public Coupon validateCoupon(String code, BigDecimal subtotal) {
        Coupon c = coupons.findByCodeIgnoreCase(code.trim()).orElseThrow(() -> new BadRequestException("Invalid coupon code"));
        if (!c.isActive()) throw new BadRequestException("Coupon is not active");
        if (c.getExpiryDate().isBefore(LocalDate.now())) throw new BadRequestException("Coupon has expired");
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit()) throw new BadRequestException("Coupon usage limit reached");
        if (subtotal.compareTo(c.getMinOrderValue()) < 0) throw new BadRequestException("Minimum order value for this coupon is ₹" + c.getMinOrderValue());
        return c;
    }

    /** strict=true throws on a bad coupon (apply/checkout); strict=false silently drops it (cart display). */
    public Totals calculate(BigDecimal subtotal, String couponCode, boolean strict) {
        BigDecimal discount = BigDecimal.ZERO; String applied = null;
        if (couponCode != null && !couponCode.isBlank()) {
            try {
                Coupon c = validateCoupon(couponCode, subtotal);
                discount = subtotal.multiply(c.getDiscountPercent()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                applied = c.getCode();
            } catch (BadRequestException e) { if (strict) throw e; }
        }
        BigDecimal afterDiscount = subtotal.subtract(discount);
        BigDecimal shipping = (afterDiscount.signum() == 0 || afterDiscount.compareTo(freeThreshold) >= 0) ? BigDecimal.ZERO : shippingCharge;
        return new Totals(subtotal, discount, shipping, afterDiscount.add(shipping), applied);
    }
}
