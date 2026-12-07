package com.ecommerce.dto;

import com.ecommerce.entity.Address;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class ShopDtos {
    private ShopDtos() {}

    public record CartItemRequest(@NotNull Long productId, @Min(1) int quantity) {}
    public record QuantityRequest(@Min(value = 1, message = "Minimum quantity is 1") int quantity) {}
    public record CouponApplyRequest(@NotBlank String code) {}

    public record CartLine(Long itemId, Long productId, String name, String image, BigDecimal unitPrice,
                           BigDecimal originalPrice, int quantity, int stock, BigDecimal lineTotal, boolean available) {}
    public record CartResponse(List<CartLine> items, int itemCount, BigDecimal subtotal, BigDecimal discount,
                               BigDecimal shipping, BigDecimal total, String couponCode) {}

    public record AddressRequest(
            @NotBlank String fullName,
            @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "Mobile must be 10 digits") String mobile,
            @NotBlank String houseNumber,
            @NotBlank String street,
            @NotBlank String city,
            @NotBlank String state,
            @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "PIN code must be 6 digits") String pinCode,
            String country,
            boolean defaultAddress) {}

    public record AddressResponse(Long id, String fullName, String mobile, String houseNumber, String street, String city,
                                  String state, String pinCode, String country, boolean defaultAddress) {
        public static AddressResponse from(Address a) {
            return new AddressResponse(a.getId(), a.getFullName(), a.getMobile(), a.getHouseNumber(), a.getStreet(), a.getCity(),
                    a.getState(), a.getPinCode(), a.getCountry(), a.isDefaultAddress());
        }
    }
}
