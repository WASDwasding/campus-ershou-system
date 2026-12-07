package com.campus.ershou.book.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateAssessmentRequest(
        @NotBlank(message = "书类不能为空")
        String bookKind,
        @Size(max = 30, message = "书名最多 30 字")
        String title,
        @NotNull(message = "照片不能为空")
        @Size(min = 3, max = 4, message = "需要封面、书脊、内页，教材另加版权页")
        List<@Valid BookPhotoRequest> photos
) {
    public CreateAssessmentRequest {
        bookKind = bookKind == null ? null : bookKind.trim().toUpperCase();
        title = blankToNull(title);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
