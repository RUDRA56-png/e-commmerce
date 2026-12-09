package com.ecommerce.service;

import com.ecommerce.entity.StoredImage;
import com.ecommerce.repository.StoredImageRepository;
import com.ecommerce.exception.BadRequestException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import java.util.Set;

@Service
public class FileStorageService {

    private static final Set<String> EXT =
            Set.of("jpg", "jpeg", "png", "webp");

    private final StoredImageRepository repository;

    public FileStorageService(StoredImageRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String storeImage(MultipartFile file) {

        if (file.isEmpty()) {
            throw new BadRequestException("Empty file");
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BadRequestException(
                    "Maximum image size is 5MB");
        }

        String original = file.getOriginalFilename() == null
                ? "" : file.getOriginalFilename();

        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1)
                    .toLowerCase(Locale.ROOT)
                : "";

        if (!EXT.contains(ext)) {
            throw new BadRequestException(
                    "Only JPG, PNG or WEBP images are allowed");
        }

        String contentType = switch (ext) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> throw new BadRequestException(
                    "Invalid image type");
        };

        try {
            byte[] data = file.getBytes();

            if (!validSignature(data, ext)) {
                throw new BadRequestException("Invalid image file");
            }

            String name = UUID.randomUUID() + "." + ext;

            StoredImage image = new StoredImage(
                    name,
                    contentType,
                    data
            );

            repository.save(image);

            return "/uploads/db/" + name;

        } catch (IOException e) {
            throw new BadRequestException(
                    "Could not store image");
        }
    }

    private boolean validSignature(byte[] b, String ext) {

        return switch (ext) {
            case "jpg", "jpeg" ->
                    b.length >= 3 &&
                    (b[0] & 255) == 255 &&
                    (b[1] & 255) == 216 &&
                    (b[2] & 255) == 255;

            case "png" ->
                    b.length >= 8 &&
                    (b[0] & 255) == 137 &&
                    b[1] == 80 &&
                    b[2] == 78 &&
                    b[3] == 71 &&
                    b[4] == 13 &&
                    b[5] == 10 &&
                    b[6] == 26 &&
                    b[7] == 10;

            case "webp" ->
                    b.length >= 12 &&
                    b[0] == 'R' &&
                    b[1] == 'I' &&
                    b[2] == 'F' &&
                    b[3] == 'F' &&
                    b[8] == 'W' &&
                    b[9] == 'E' &&
                    b[10] == 'B' &&
                    b[11] == 'P';

            default -> false;
        };
    }

    @Transactional
    public void delete(String url) {

        if (url == null) return;

        String prefix = "/uploads/db/";

        if (url.startsWith(prefix)) {

            String id = url.substring(prefix.length());

            repository.deleteById(id);
        }

        // Preserve existing GitHub filesystem images.
    }
}