package com.ecommerce.controller;

import com.ecommerce.dto.CatalogDtos.ProductResponse;
import com.ecommerce.service.WishlistService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/wishlist")
public class WishlistController {
    private final WishlistService wishlist;
    public WishlistController(WishlistService w) { wishlist = w; }

    @GetMapping public List<ProductResponse> get() { return wishlist.get(); }
    @PostMapping("/{productId}") public List<ProductResponse> add(@PathVariable Long productId) { return wishlist.add(productId); }
    @DeleteMapping("/{productId}") public List<ProductResponse> remove(@PathVariable Long productId) { return wishlist.remove(productId); }
    @PostMapping("/{productId}/move-to-cart") public List<ProductResponse> move(@PathVariable Long productId) { return wishlist.moveToCart(productId); }
}
