package com.ecommerce.config;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
public class RazorpayConfig {
    @Bean @Lazy
    public RazorpayClient razorpayClient(@Value("${razorpay.key-id:}") String keyId,
                                         @Value("${razorpay.key-secret:}") String secret) throws RazorpayException {
        keyId = keyId.strip(); secret = secret.strip();
        if (keyId.isBlank() || secret.isBlank())
            throw new IllegalStateException("RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET are not configured");
        return new RazorpayClient(keyId, secret);
    }
}
