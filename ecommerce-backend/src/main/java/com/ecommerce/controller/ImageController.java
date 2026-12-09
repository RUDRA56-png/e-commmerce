package com.ecommerce.controller;

import com.ecommerce.repository.StoredImageRepository;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/uploads/db")
public class ImageController {

    private final StoredImageRepository repository;

    public ImageController(StoredImageRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getImage(
            @PathVariable String id) {

        return repository.findById(id)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(
                                image.getContentType()))
                        .contentLength(image.getData().length)
                        .cacheControl(CacheControl
                                .maxAge(1, TimeUnit.DAYS)
                                .cachePublic())
                        .body(image.getData()))
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }
}