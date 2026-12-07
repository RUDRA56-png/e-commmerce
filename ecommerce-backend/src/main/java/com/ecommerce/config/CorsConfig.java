package com.ecommerce.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * CORS itself is configured in SecurityConfig (so it applies before authentication).
 * This class serves uploaded product images from /uploads/**.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Value("${app.upload.dir}") private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry r) {
        r.addResourceHandler("/uploads/**").addResourceLocations(Path.of(uploadDir).toAbsolutePath().toUri().toString() + "/");
    }
}
