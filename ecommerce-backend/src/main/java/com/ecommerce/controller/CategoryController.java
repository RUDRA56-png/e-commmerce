package com.ecommerce.controller;

import com.ecommerce.dto.CatalogDtos.*;
import com.ecommerce.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
public class CategoryController {
    private final CategoryService categories;
    public CategoryController(CategoryService c) { categories = c; }

    @GetMapping("/api/categories") public List<CategoryResponse> list() { return categories.list(); }
    @PostMapping("/api/admin/categories") public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(categories.create(r)); }
    @PutMapping("/api/admin/categories/{id}") public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest r) { return categories.update(id, r); }
    @PostMapping(value = "/api/admin/categories/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CategoryResponse image(@PathVariable Long id, @RequestParam("file") MultipartFile file) { return categories.setImage(id, file); }
    @DeleteMapping("/api/admin/categories/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { categories.delete(id); return ResponseEntity.noContent().build(); }
}
