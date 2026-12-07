package com.campus.ershou.book.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BookDisputeRequest(
        @NotBlank(message = "说明不能为空")
        @Size(max = 300, message = "说明最多 300 字")
        String description,
        @Size(max = 6, message = "补充照片最多 6 张")
        List<String> evidenceFileIds
) {
    public BookDisputeRequest {
        description = description == null ? null : description.trim();
    }
}
