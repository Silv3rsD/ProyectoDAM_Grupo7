package com.example.demo.dto;

import java.time.LocalDateTime;

import com.example.demo.model.Document;

public record DocumentResponse(
        Long id,
        String originalFilename,
        String contentType,
        Long fileSize,
        LocalDateTime createdAt) {

    public static DocumentResponse from(Document d) {
        return new DocumentResponse(d.getId(), d.getOriginalFilename(), d.getContentType(), d.getFileSize(),
                d.getCreatedAt());
    }
}