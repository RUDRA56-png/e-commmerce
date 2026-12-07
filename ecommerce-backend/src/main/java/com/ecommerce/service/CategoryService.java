package com.ecommerce.service;

import com.ecommerce.dto.CatalogDtos.*;
import com.ecommerce.entity.Category;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@Service
public class CategoryService {
    private final CategoryRepository categories; private final ProductRepository products;
    private final FileStorageService files;
    public CategoryService(CategoryRepository c, ProductRepository p, FileStorageService f) { this.categories = c; this.products = p; this.files = f; }

    @Transactional
    public CategoryResponse setImage(Long id, MultipartFile file) {
        Category c = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        String old = c.getImageUrl();
        c.setImageUrl(files.storeImage(file));
        files.delete(old);
        return CategoryResponse.from(c);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return categories.findAll().stream().map(c -> CategoryResponse.from(c, products.countByCategoryIdAndActiveTrue(c.getId()))).toList();
    }

    @Transactional
    public CategoryResponse create(CategoryRequest r) {
        if (categories.existsByNameIgnoreCase(r.name().trim())) throw new BadRequestException("Category already exists");
        Category c = new Category();
        c.setName(r.name().trim()); c.setDescription(r.description()); c.setImageUrl(r.imageUrl());
        return CategoryResponse.from(categories.save(c));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest r) {
        Category c = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (!c.getName().equalsIgnoreCase(r.name().trim()) && categories.existsByNameIgnoreCase(r.name().trim()))
            throw new BadRequestException("Category already exists");
        c.setName(r.name().trim()); c.setDescription(r.description()); c.setImageUrl(r.imageUrl());
        return CategoryResponse.from(c);
    }

    @Transactional
    public void delete(Long id) {
        if (!categories.existsById(id)) throw new ResourceNotFoundException("Category not found");
        if (products.countByCategoryIdAndActiveTrue(id) > 0) throw new BadRequestException("Category still has products. Move or delete them first.");
        categories.deleteById(id);
    }
}
