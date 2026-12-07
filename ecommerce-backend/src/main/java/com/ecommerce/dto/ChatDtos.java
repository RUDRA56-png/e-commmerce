package com.ecommerce.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public final class ChatDtos {
    private ChatDtos() {}
    public record Msg(@NotBlank String role, @NotBlank @Size(max = 500) String content) {}
    public record ChatRequest(@NotEmpty @Size(max = 12) List<@Valid Msg> messages) {}
    public record ChatProduct(Long id, String name, BigDecimal price, String image) {}
    /** source = "gemini", "huggingface" or "faq" (built-in answers when no API key / model unavailable). */
    public record ChatResponse(String reply, List<ChatProduct> products, String source) {}
}
