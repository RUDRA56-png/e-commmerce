package com.ecommerce.controller;

import com.ecommerce.dto.ChatDtos.*;
import com.ecommerce.service.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController @RequestMapping("/api/chat")
public class ChatController {
    private static final int LIMIT_PER_MINUTE = 20;
    private final ChatService chat;
    private final Map<String, long[]> windows = new ConcurrentHashMap<>();   // ip -> {windowStartMillis, count}

    public ChatController(ChatService chat) { this.chat = chat; }

    @PostMapping
    public ResponseEntity<?> send(@Valid @RequestBody ChatRequest r, HttpServletRequest http) {
        long now = System.currentTimeMillis();
        long[] w = windows.compute(http.getRemoteAddr(), (k, v) -> (v == null || now - v[0] > 60_000) ? new long[]{now, 1} : new long[]{v[0], v[1] + 1});
        if (w[1] > LIMIT_PER_MINUTE) return ResponseEntity.status(429).body(Map.of("status", 429, "message", "You are sending messages too fast. Please wait a moment."));
        if (windows.size() > 10_000) windows.clear();
        return ResponseEntity.ok(chat.reply(r));
    }
}
