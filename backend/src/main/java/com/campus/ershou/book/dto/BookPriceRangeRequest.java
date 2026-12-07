package com.campus.ershou.book.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookPriceRangeRequest(
        @NotBlank(message = "书名不能为空")
        @Size(min = 2, max = 30, message = "书名长度为 2–30")
        String title,
        @NotBlank(message = "成色不能为空")
        String grade
) {
    public BookPriceRangeRequest {
        title = title == null ? null : title.trim();
        grade = grade == null ? null : grade.trim().toUpperCase();
    }
}
