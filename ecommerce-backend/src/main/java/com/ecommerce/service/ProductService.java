package com.ecommerce.service;

import com.ecommerce.dto.CatalogDtos.*;
import com.ecommerce.entity.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository products; private final CategoryRepository categories; private final FileStorageService files;
    private final OrderItemRepository orderItems; private final CartItemRepository cartItems;
    private final WishlistItemRepository wishlistItems; private final ReviewRepository reviews;
    @Value("${app.inventory.low-stock-threshold}") private int lowStock;

    public ProductService(ProductRepository p, CategoryRepository c, FileStorageService f, OrderItemRepository oi,
                          CartItemRepository ci, WishlistItemRepository wi, ReviewRepository rv) {
        this.products = p; this.categories = c; this.files = f; this.orderItems = oi; this.cartItems = ci; this.wishlistItems = wi; this.reviews = rv;
    }

    private Sort sortFor(String sort) {
        return switch (sort == null ? "newest" : sort) {
            case "price_asc" -> Sort.by("finalPrice").ascending();
            case "price_desc" -> Sort.by("finalPrice").descending();
            case "popularity" -> Sort.by(Sort.Order.desc("soldCount"), Sort.Order.desc("id"));
            case "rating" -> Sort.by(Sort.Order.desc("rating"), Sort.Order.desc("ratingCount"));
            default -> Sort.by("createdAt").descending();
        };
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(String q, Long categoryId, BigDecimal min, BigDecimal max, String sort,
                                              Boolean onOffer, boolean includeInactive, int page, int size) {
        Specification<Product> spec = (root, cq, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (!includeInactive) ps.add(cb.isTrue(root.get("active")));
            if (q != null && !q.isBlank()) ps.add(cb.like(cb.lower(root.get("name")), "%" + q.trim().toLowerCase() + "%"));
            if (categoryId != null) ps.add(cb.equal(root.get("category").get("id"), categoryId));
            if (min != null) ps.add(cb.greaterThanOrEqualTo(root.get("finalPrice"), min));
            if (max != null) ps.add(cb.lessThanOrEqualTo(root.get("finalPrice"), max));
            if (Boolean.TRUE.equals(onOffer)) ps.add(cb.isNotNull(root.get("discountPrice")));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Page<Product> p = products.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), sortFor(sort)));
        return new PageResponse<>(p.getContent().stream().map(ProductResponse::from).toList(), p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }

    private static final java.util.Set<String> STOP = java.util.Set.of("the", "and", "for", "with", "show", "want", "need", "buy", "any", "have", "best", "price",
            "deal", "deals", "good", "cheap", "some", "please", "can", "you", "me", "what", "which", "looking", "find", "get", "give", "tell", "about", "available", "product", "products");

    /** Used by the chatbot: finds up to 4 active products matching words in the customer's message (name or category). */
    @Transactional(readOnly = true)
    public List<com.ecommerce.dto.ChatDtos.ChatProduct> chatSearch(String text) {
        java.util.Map<Long, Product> found = new java.util.LinkedHashMap<>();
        int used = 0;
        for (String w : text.toLowerCase().split("[^a-z0-9]+")) {
            if (w.length() < 3 || STOP.contains(w) || used >= 4) continue;
            used++;
            String k = w.length() > 3 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w;
            products.findTop4ByActiveTrueAndNameContainingIgnoreCase(k).forEach(p -> found.putIfAbsent(p.getId(), p));
            if (found.size() < 4) products.findTop4ByActiveTrueAndCategoryNameContainingIgnoreCase(k).forEach(p -> found.putIfAbsent(p.getId(), p));
        }
        return found.values().stream().limit(4).map(p -> new com.ecommerce.dto.ChatDtos.ChatProduct(p.getId(), p.getName(), p.getFinalPrice(),
                p.getImages().isEmpty() ? null : p.getImages().get(0).getUrl())).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id, boolean admin) {
        Product p = products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!p.isActive() && !admin) throw new ResourceNotFoundException("Product not found");
        return ProductResponse.from(p);
    }

    private void apply(Product p, ProductRequest r) {
        if (r.discountPrice() != null && r.discountPrice().compareTo(r.price()) >= 0)
            throw new BadRequestException("Discount price must be less than price");
        Category c = categories.findById(r.categoryId()).orElseThrow(() -> new BadRequestException("Category not found"));
        p.setName(r.name().trim()); p.setDescription(r.description()); p.setCategory(c); p.setBrand(r.brand());
        p.setPrice(r.price()); p.setDiscountPrice(r.discountPrice()); p.setStockQuantity(r.stockQuantity());
    }

    @Transactional
    public ProductResponse create(ProductRequest r) { Product p = new Product(); apply(p, r); return ProductResponse.from(products.save(p)); }

    @Transactional
    public ProductResponse update(Long id, ProductRequest r) {
        Product p = products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        apply(p, r);
        return ProductResponse.from(p);
    }

    /**
     * Permanently deletes the product (and its images, cart/wishlist entries, reviews) when it was never ordered.
     * Products that appear in past orders are deactivated instead, so order history stays intact.
     * Returns true if permanently deleted, false if only deactivated.
     */
    @Transactional
    public boolean delete(Long id) {
        Product p = products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (orderItems.existsByProductId(id)) { p.setActive(false); return false; }
        cartItems.deleteByProductId(id); wishlistItems.deleteByProductId(id); reviews.deleteByProductId(id);
        List<String> urls = p.getImages().stream().map(ProductImage::getUrl).toList();
        products.delete(p);
        products.flush();
        urls.forEach(files::delete);
        return true;
    }

    @Transactional
    public ProductResponse restore(Long id) {
        Product p = products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        p.setActive(true);
        return ProductResponse.from(p);
    }

    @Transactional
    public ProductResponse setStock(Long id, int qty) {
        Product p = products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        p.setStockQuantity(qty);
        return ProductResponse.from(p);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> lowStock() {
        return products.findByActiveTrueAndStockQuantityLessThanEqualOrderByStockQuantityAsc(lowStock).stream().map(ProductResponse::from).toList();
    }

    @Transactional
    public ProductResponse addImages(Long id, List<MultipartFile> uploads) {
        Product p = products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (p.getImages().size() + uploads.size() > 8) throw new BadRequestException("A product can have at most 8 images");
        for (MultipartFile f : uploads) {
            ProductImage img = new ProductImage();
            img.setProduct(p); img.setUrl(files.storeImage(f));
            p.getImages().add(img);
        }
        return ProductResponse.from(products.save(p));
    }

    @Transactional
    public ProductResponse deleteImage(Long productId, Long imageId) {
        Product p = products.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        ProductImage img = p.getImages().stream().filter(i -> i.getId().equals(imageId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        p.getImages().remove(img);
        files.delete(img.getUrl());
        return ProductResponse.from(p);
    }
}
