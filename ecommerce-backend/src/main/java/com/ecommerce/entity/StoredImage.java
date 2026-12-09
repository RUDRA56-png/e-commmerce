package com.ecommerce.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "stored_images")
public class StoredImage {

    @Id
    @Column(length = 100)
    private String id;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;

    public StoredImage() {
    }

    public StoredImage(String id, String contentType, byte[] data) {
        this.id = id;
        this.contentType = contentType;
        this.data = data;
    }

    public String getId() {
        return id;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getData() {
        return data;
    }
}