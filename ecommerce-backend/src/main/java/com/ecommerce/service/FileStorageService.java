package com.ecommerce.service;

import com.ecommerce.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Set<String> EXT = Set.of("jpg", "jpeg", "png", "webp");
    private final Path root;

    public FileStorageService(@Value("${app.upload.dir}") String dir) { this.root = Path.of(dir).toAbsolutePath().normalize(); }

    /** Saves an image under a random name (never trusts the client filename) and returns its public URL path. */
    public String storeImage(MultipartFile file) {
        if (file.isEmpty()) throw new BadRequestException("Empty file");
        String ct = file.getContentType();
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (ct == null || !ct.startsWith("image/") || !EXT.contains(ext))
            throw new BadRequestException("Only JPG, PNG or WEBP images are allowed");
        try {
            Path dir = root.resolve("products");
            Files.createDirectories(dir);
            String name = UUID.randomUUID() + "." + ext;
            Files.copy(file.getInputStream(), dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/products/" + name;
        } catch (IOException e) {
            throw new BadRequestException("Could not store file");
        }
    }

    public void delete(String url) {
        try {
            if (url != null && url.startsWith("/uploads/products/"))
                Files.deleteIfExists(root.resolve("products").resolve(Path.of(url).getFileName().toString()));
        } catch (IOException ignored) { }
    }
}
