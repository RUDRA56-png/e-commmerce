package com.ecommerce.service;

import com.ecommerce.dto.ShopDtos.*;
import com.ecommerce.entity.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Service
public class CartService {
    private final CartRepository carts; private final ProductRepository products; private final PricingService pricing; private final CurrentUser currentUser;

    public CartService(CartRepository c, ProductRepository p, PricingService pr, CurrentUser cu) { carts = c; products = p; pricing = pr; currentUser = cu; }

    @Transactional
    public Cart getOrCreate(User u) {
        return carts.findByUserId(u.getId()).orElseGet(() -> { Cart c = new Cart(); c.setUser(u); return carts.save(c); });
    }

    public CartResponse build(Cart cart) {
        BigDecimal subtotal = BigDecimal.ZERO; int count = 0;
        List<CartLine> lines = new java.util.ArrayList<>();
        for (CartItem i : cart.getItems()) {
            Product p = i.getProduct();
            BigDecimal line = p.getFinalPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
            subtotal = subtotal.add(line); count += i.getQuantity();
            lines.add(new CartLine(i.getId(), p.getId(), p.getName(), p.getImages().isEmpty() ? null : p.getImages().get(0).getUrl(),
                    p.getFinalPrice(), p.getPrice(), i.getQuantity(), p.getStockQuantity(), line, p.isActive() && p.getStockQuantity() >= i.getQuantity()));
        }
        PricingService.Totals t = pricing.calculate(subtotal, cart.getCouponCode(), false);
        return new CartResponse(lines, count, t.subtotal(), t.discount(), t.shipping(), t.total(), t.couponCode());
    }

    @Transactional
    public CartResponse get() { return build(getOrCreate(currentUser.get())); }

    @Transactional
    public CartResponse addItem(CartItemRequest r) {
        Cart cart = getOrCreate(currentUser.get());
        Product p = products.findById(r.productId()).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!p.isActive() || p.getStockQuantity() <= 0) throw new BadRequestException("Product is currently unavailable");
        CartItem item = cart.getItems().stream().filter(i -> i.getProduct().getId().equals(p.getId())).findFirst().orElse(null);
        int newQty = (item == null ? 0 : item.getQuantity()) + r.quantity();
        if (newQty > p.getStockQuantity()) throw new BadRequestException("Only " + p.getStockQuantity() + " units available");
        if (item == null) { item = new CartItem(); item.setCart(cart); item.setProduct(p); cart.getItems().add(item); }
        item.setQuantity(newQty);
        return build(carts.save(cart));
    }

    @Transactional
    public CartResponse updateQuantity(Long itemId, int qty) {
        Cart cart = getOrCreate(currentUser.get());
        CartItem item = cart.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        if (qty < 1) throw new BadRequestException("Minimum quantity is 1");
        if (qty > item.getProduct().getStockQuantity()) throw new BadRequestException("Only " + item.getProduct().getStockQuantity() + " units available");
        item.setQuantity(qty);
        return build(cart);
    }

    @Transactional
    public CartResponse removeItem(Long itemId) {
        Cart cart = getOrCreate(currentUser.get());
        if (!cart.getItems().removeIf(i -> i.getId().equals(itemId))) throw new ResourceNotFoundException("Cart item not found");
        return build(cart);
    }

    @Transactional
    public CartResponse clear() {
        Cart cart = getOrCreate(currentUser.get());
        cart.getItems().clear(); cart.setCouponCode(null);
        return build(cart);
    }

    @Transactional
    public CartResponse applyCoupon(String code) {
        Cart cart = getOrCreate(currentUser.get());
        BigDecimal subtotal = cart.getItems().stream().map(i -> i.getProduct().getFinalPrice().multiply(BigDecimal.valueOf(i.getQuantity()))).reduce(BigDecimal.ZERO, BigDecimal::add);
        cart.setCouponCode(pricing.validateCoupon(code, subtotal).getCode());
        return build(cart);
    }

    @Transactional
    public CartResponse removeCoupon() { Cart cart = getOrCreate(currentUser.get()); cart.setCouponCode(null); return build(cart); }

    /** Called after successful payment: removes only the purchased products. */
    @Transactional
    public void clearPurchased(User u, Collection<Long> productIds) {
        carts.findByUserId(u.getId()).ifPresent(cart -> {
            cart.getItems().removeIf(i -> productIds.contains(i.getProduct().getId()));
            if (cart.getItems().isEmpty()) cart.setCouponCode(null);
        });
    }
}
