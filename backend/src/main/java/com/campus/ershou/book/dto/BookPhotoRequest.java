package com.campus.ershou.book.dto;

import jakarta.validation.constraints.NotBlank;

public record BookPhotoRequest(
        @NotBlank(message = "照片不能为空")
        String fileId,
        @NotBlank(message = "照片角度不能为空")
        String role
) {
    public BookPhotoRequest {
        fileId = fileId == null ? null : fileId.trim();
        role = role == null ? null : role.trim().toUpperCase();
    }
}
