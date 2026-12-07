package com.ecommerce.controller;

import com.ecommerce.dto.ShopDtos.*;
import com.ecommerce.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/cart")
public class CartController {
    private final CartService cart;
    public CartController(CartService cart) { this.cart = cart; }

    @GetMapping public CartResponse get() { return cart.get(); }
    @PostMapping("/items") public CartResponse add(@Valid @RequestBody CartItemRequest r) { return cart.addItem(r); }
    @PutMapping("/items/{id}") public CartResponse update(@PathVariable Long id, @Valid @RequestBody QuantityRequest r) { return cart.updateQuantity(id, r.quantity()); }
    @DeleteMapping("/items/{id}") public CartResponse remove(@PathVariable Long id) { return cart.removeItem(id); }
    @DeleteMapping("/clear") public CartResponse clear() { return cart.clear(); }
    @PostMapping("/coupon") public CartResponse coupon(@Valid @RequestBody CouponApplyRequest r) { return cart.applyCoupon(r.code()); }
    @DeleteMapping("/coupon") public CartResponse removeCoupon() { return cart.removeCoupon(); }
}
