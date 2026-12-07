package com.ecommerce.dto;

import com.ecommerce.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record CategoryRequest(@NotBlank @Size(max = 100) String name, @Size(max = 500) String description, String imageUrl) {}
    public record CategoryResponse(Long id, String name, String description, String imageUrl, long productCount) {
        public static CategoryResponse from(Category c) { return from(c, 0); }
        public static CategoryResponse from(Category c, long productCount) { return new CategoryResponse(c.getId(), c.getName(), c.getDescription(), c.getImageUrl(), productCount); }
    }

    public record ProductRequest(
            @NotBlank @Size(max = 255) String name,
            String description,
            @NotNull Long categoryId,
            @Size(max = 100) String brand,
            @NotNull @DecimalMin(value = "0.01", message = "Price must be positive") BigDecimal price,
            @DecimalMin(value = "0.01", message = "Discount price must be positive") BigDecimal discountPrice,
            @NotNull @Min(value = 0, message = "Stock cannot be negative") Integer stockQuantity) {}

    public record StockRequest(@NotNull @Min(0) Integer stockQuantity) {}

    public record ProductResponse(Long id, String name, String description, Long categoryId, String categoryName, String brand,
                                  BigDecimal price, BigDecimal discountPrice, BigDecimal finalPrice, int stockQuantity,
                                  boolean inStock, boolean active, BigDecimal rating, int ratingCount, int soldCount,
                                  List<String> images, List<Long> imageIds, LocalDateTime createdAt) {
        public static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getCategory().getId(), p.getCategory().getName(),
                    p.getBrand(), p.getPrice(), p.getDiscountPrice(), p.getFinalPrice(), p.getStockQuantity(),
                    p.getStockQuantity() > 0 && p.isActive(), p.isActive(), p.getRating(), p.getRatingCount(), p.getSoldCount(),
                    p.getImages().stream().map(ProductImage::getUrl).toList(),
                    p.getImages().stream().map(ProductImage::getId).toList(), p.getCreatedAt());
        }
    }

    public record PageResponse<T>(List<T> content, int page, int totalPages, long totalElements) {}

    public record ReviewRequest(@Min(1) @Max(5) int rating, @Size(max = 1000) String comment) {}
    public record ReviewResponse(Long id, String userName, Long productId, String productName, int rating, String comment, LocalDateTime createdAt) {
        public static ReviewResponse from(Review r) {
            return new ReviewResponse(r.getId(), r.getUser().getFullName(), r.getProduct().getId(), r.getProduct().getName(),
                    r.getRating(), r.getComment(), r.getCreatedAt());
        }
    }
}
