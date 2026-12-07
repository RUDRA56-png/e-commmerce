package com.ecommerce.service;

import com.ecommerce.dto.CatalogDtos.ProductResponse;
import com.ecommerce.dto.ShopDtos.CartItemRequest;
import com.ecommerce.entity.*;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WishlistService {
    private final WishlistRepository wishlists; private final ProductRepository products; private final CartService cartService; private final CurrentUser currentUser;
    public WishlistService(WishlistRepository w, ProductRepository p, CartService c, CurrentUser cu) { wishlists = w; products = p; cartService = c; currentUser = cu; }

    private Wishlist getOrCreate(User u) {
        return wishlists.findByUserId(u.getId()).orElseGet(() -> { Wishlist w = new Wishlist(); w.setUser(u); return wishlists.save(w); });
    }
    private List<ProductResponse> view(Wishlist w) { return w.getItems().stream().map(i -> ProductResponse.from(i.getProduct())).toList(); }

    @Transactional
    public List<ProductResponse> get() { return view(getOrCreate(currentUser.get())); }

    @Transactional
    public List<ProductResponse> add(Long productId) {
        Wishlist w = getOrCreate(currentUser.get());
        Product p = products.findById(productId).filter(Product::isActive).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (w.getItems().stream().noneMatch(i -> i.getProduct().getId().equals(productId))) {   // no duplicates
            WishlistItem i = new WishlistItem(); i.setWishlist(w); i.setProduct(p); w.getItems().add(0, i);
        }
        return view(wishlists.save(w));
    }

    @Transactional
    public List<ProductResponse> remove(Long productId) {
        Wishlist w = getOrCreate(currentUser.get());
        w.getItems().removeIf(i -> i.getProduct().getId().equals(productId));
        return view(w);
    }

    @Transactional
    public List<ProductResponse> moveToCart(Long productId) {
        cartService.addItem(new CartItemRequest(productId, 1));   // validates stock/availability first
        return remove(productId);
    }
}
