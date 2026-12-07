package com.ecommerce.service;

import com.ecommerce.dto.CatalogDtos.*;
import com.ecommerce.entity.*;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ReviewService {
    private final ReviewRepository reviews; private final ProductRepository products; private final OrderRepository orders; private final CurrentUser currentUser;
    public ReviewService(ReviewRepository r, ProductRepository p, OrderRepository o, CurrentUser c) { reviews = r; products = p; orders = o; currentUser = c; }

    @Transactional(readOnly = true)
    public List<ReviewResponse> forProduct(Long productId) { return reviews.findByProductIdOrderByCreatedAtDesc(productId).stream().map(ReviewResponse::from).toList(); }

    @Transactional(readOnly = true)
    public List<ReviewResponse> recent() { return reviews.findTop6ByOrderByCreatedAtDesc().stream().map(ReviewResponse::from).toList(); }

    @Transactional
    public ReviewResponse add(Long productId, ReviewRequest r) {
        User u = currentUser.get();
        Product p = products.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!orders.hasPurchased(u.getId(), productId, OrderStatus.DELIVERED)) throw new BadRequestException("Only customers who received this product can review it");
        if (reviews.existsByUserIdAndProductId(u.getId(), productId)) throw new BadRequestException("You have already reviewed this product");
        Review rv = new Review();
        rv.setUser(u); rv.setProduct(p); rv.setRating(r.rating()); rv.setComment(r.comment());
        reviews.saveAndFlush(rv);
        p.setRating(BigDecimal.valueOf(reviews.averageRating(productId)).setScale(2, RoundingMode.HALF_UP));
        p.setRatingCount((int) reviews.countByProductId(productId));
        return ReviewResponse.from(rv);
    }
}
