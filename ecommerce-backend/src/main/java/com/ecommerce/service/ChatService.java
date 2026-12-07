package com.ecommerce.service;

import com.ecommerce.dto.ChatDtos.*;
import com.ecommerce.exception.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/**
 * "Chat with us" assistant. Uses a Hugging Face hosted LLM when HF_API_KEY is set (key stays on the server),
 * and falls back to built-in FAQ answers otherwise. Product names/prices come from our database only.
 */
@Service
public class ChatService {
    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private final ProductService products; private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    @Value("${chat.provider:auto}") private String provider;
    @Value("${gemini.api-key:}") private String geminiKey;
    @Value("${gemini.model:gemini-2.5-flash}") private String geminiModel;
    @Value("${gemini.url:https://generativelanguage.googleapis.com/v1beta/models}") private String geminiUrl;
    @Value("${huggingface.api-key:}") private String apiKey;
    @Value("${huggingface.model}") private String model;
    @Value("${huggingface.url}") private String url;
    @Value("${app.shipping.free-threshold}") private BigDecimal freeThreshold;
    @Value("${app.shipping.charge}") private BigDecimal shippingCharge;
    @Value("${app.return-window-days}") private int returnDays;

    public ChatService(ProductService products, ObjectMapper mapper) { this.products = products; this.mapper = mapper; }

    public ChatResponse reply(ChatRequest req) {
        for (Msg m : req.messages()) if (!m.role().equals("user") && !m.role().equals("assistant")) throw new BadRequestException("Invalid message role");
        String last = req.messages().get(req.messages().size() - 1).content();
        List<ChatProduct> found = products.chatSearch(last);

        boolean useGemini = !geminiKey.isBlank() && (provider.equals("auto") || provider.equals("gemini"));
        boolean useHf = !apiKey.isBlank() && (provider.equals("auto") || provider.equals("huggingface"));
        if (useGemini) {
            try {
                String text = callGemini(req.messages(), found);
                if (text != null && !text.isBlank()) return new ChatResponse(text.trim(), found, "gemini");
            } catch (Exception e) {
                log.warn("Gemini call failed, trying next option: {}", e.toString());
            }
        }
        if (useHf) {
            try {
                String text = callModel(req.messages(), found);
                if (text != null && !text.isBlank()) return new ChatResponse(text.trim(), found, "huggingface");
            } catch (Exception e) {
                log.warn("Hugging Face call failed, using FAQ fallback: {}", e.toString());
            }
        }
        return new ChatResponse(faq(last, found), found, "faq");
    }

    private String system(List<ChatProduct> found) {
        StringBuilder sb = new StringBuilder("You are Unimart's friendly shopping assistant for an Indian e-commerce store. Be concise (max 4 short sentences). ")
            .append("Facts: delivery is free for orders of Rs ").append(freeThreshold).append(" and above, otherwise Rs ").append(shippingCharge)
            .append(". Returns are accepted within ").append(returnDays).append(" days of delivery from My Orders. Payments: UPI, debit/credit cards, net banking, and cash on delivery. ")
            .append("Orders can be tracked and cancelled in My Orders. Coupons are applied in the cart. ")
            .append("Only talk about shopping and this store. Never invent products, prices, stock or order details; if you do not know, suggest contacting support. Prices are in rupees.");
        if (!found.isEmpty()) {
            sb.append("\nProducts matching the customer's message (use only these when recommending):");
            for (ChatProduct p : found) sb.append("\n- ").append(p.name()).append(" - Rs ").append(p.price());
        }
        return sb.toString();
    }

    /** Google Gemini generateContent. The key goes in a header, never in the URL or the browser. */
    private String callGemini(List<Msg> history, List<ChatProduct> found) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.putObject("systemInstruction").putArray("parts").addObject().put("text", system(found));
        ArrayNode contents = body.putArray("contents");
        for (Msg m : history) {
            if (contents.isEmpty() && m.role().equals("assistant")) continue;   // Gemini requires the first turn to be from the user
            ObjectNode c = contents.addObject();
            c.put("role", m.role().equals("assistant") ? "model" : "user");
            c.putArray("parts").addObject().put("text", m.content());
        }
        ObjectNode gc = body.putObject("generationConfig");
        gc.put("maxOutputTokens", 400); gc.put("temperature", 0.5);

        HttpRequest r = HttpRequest.newBuilder(URI.create(geminiUrl + "/" + geminiModel + ":generateContent")).timeout(Duration.ofSeconds(25))
                .header("x-goog-api-key", geminiKey).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
        HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) throw new IllegalStateException("HTTP " + resp.statusCode() + ": " + resp.body().substring(0, Math.min(200, resp.body().length())));
        JsonNode text = mapper.readTree(resp.body()).path("candidates").path(0).path("content").path("parts").path(0).path("text");
        return text.isMissingNode() ? null : text.asText();
    }

    private String callModel(List<Msg> history, List<ChatProduct> found) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", model); body.put("max_tokens", 300); body.put("temperature", 0.5);
        ArrayNode msgs = body.putArray("messages");
        msgs.addObject().put("role", "system").put("content", system(found));
        for (Msg m : history) msgs.addObject().put("role", m.role()).put("content", m.content());

        HttpRequest r = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25))
                .header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
        HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) throw new IllegalStateException("HTTP " + resp.statusCode() + ": " + resp.body().substring(0, Math.min(200, resp.body().length())));
        JsonNode content = mapper.readTree(resp.body()).path("choices").path(0).path("message").path("content");
        return content.isMissingNode() ? null : content.asText();
    }

    private static boolean has(String t, String... words) { for (String w : words) if (t.contains(w)) return true; return false; }

    private String faq(String text, List<ChatProduct> found) {
        String t = text.toLowerCase();
        if (has(t, "track", "where is my", "order status", "my order")) return "You can track, cancel or download invoices for your orders under My Orders in the menu. Each order shows a live status timeline.";
        if (has(t, "return", "refund", "replace")) return "Delivered orders can be returned within " + returnDays + " days: open the order in My Orders and tap Request return. Approved refunds go back to your original payment method.";
        if (has(t, "pay", "upi", "card", "cod", "net banking", "cash")) return "Unimart accepts UPI, debit and credit cards, net banking, and cash on delivery. Card and UPI payments are handled by Razorpay — we never store your card or UPI PIN.";
        if (has(t, "deliver", "ship", "charge")) return "Delivery is free on orders of Rs " + freeThreshold + " and above; otherwise a Rs " + shippingCharge + " delivery fee applies.";
        if (has(t, "coupon", "discount code", "promo", "offer")) return "Have a coupon? Enter it in your cart under Order summary. You can also browse items marked with a discount in the Shop page.";
        if (has(t, "cancel")) return "You can cancel an order that has not shipped from My Orders. Paid orders are refunded automatically.";
        if (!found.isEmpty()) return "Here are some products that match what you asked for. Tap one to see details.";
        if (has(t, "hi", "hello", "hey")) return "Hi! I can help with products, orders, delivery, returns and payments. What do you need?";
        if (has(t, "thank")) return "You're welcome! Anything else I can help with?";
        return "I can help with products, delivery, returns, payments and order tracking. Try asking, for example, \"show me headphones\" or \"how do I return an item?\"";
    }
}
