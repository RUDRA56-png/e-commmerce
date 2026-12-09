package com.ecommerce.repository;

import com.ecommerce.entity.StoredImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StoredImageRepository
        extends JpaRepository<StoredImage, String> {
}