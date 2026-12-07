package com.ecommerce.controller;

import com.ecommerce.dto.CatalogDtos.*;
import com.ecommerce.service.ProductService;
import com.ecommerce.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
public class ProductController {
    private final ProductService products; private final ReviewService reviews;
    public ProductController(ProductService p, ReviewService r) { products = p; reviews = r; }

    @GetMapping("/api/products")
    public PageResponse<ProductResponse> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long categoryId,
                                              @RequestParam(required = false) BigDecimal minPrice, @RequestParam(required = false) BigDecimal maxPrice,
                                              @RequestParam(required = false) String sort, @RequestParam(required = false) Boolean onOffer,
                                              @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size) {
        return products.list(q, categoryId, minPrice, maxPrice, sort, onOffer, false, page, size);
    }

    @GetMapping("/api/products/search")
    public PageResponse<ProductResponse> search(@RequestParam String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size) {
        return products.list(q, null, null, null, "popularity", null, false, page, size);
    }

    @GetMapping("/api/products/{id}") public ProductResponse get(@PathVariable Long id) { return products.get(id, false); }
    @GetMapping("/api/products/{id}/reviews") public List<ReviewResponse> reviews(@PathVariable Long id) { return reviews.forProduct(id); }
    @PostMapping("/api/products/{id}/reviews") public ReviewResponse addReview(@PathVariable Long id, @Valid @RequestBody ReviewRequest r) { return reviews.add(id, r); }
    @GetMapping("/api/reviews/recent") public List<ReviewResponse> recent() { return reviews.recent(); }
}
