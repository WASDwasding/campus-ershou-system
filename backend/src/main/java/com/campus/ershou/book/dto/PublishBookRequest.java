package com.campus.ershou.book.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PublishBookRequest(
        @NotNull(message = "评估不能为空")
        Long assessmentId,
        @NotBlank(message = "书名不能为空")
        @Size(min = 2, max = 30, message = "书名长度为 2–30")
        String title,
        @NotBlank(message = "描述不能为空")
        @Size(max = 500, message = "描述最多 500 字")
        String description,
        @NotBlank(message = "书类不能为空")
        String bookKind,
        @Size(max = 40, message = "版本最多 40 字")
        String edition,
        String isbn,
        @NotBlank(message = "成色不能为空")
        String grade,
        @NotNull(message = "价格不能为空")
        @Min(value = 1, message = "价格至少 1 分")
        @Max(value = 9999900, message = "价格过高")
        Integer price,
        @Min(value = 1, message = "原价至少 1 分")
        @Max(value = 99999900, message = "原价过高")
        Integer originalPrice,
        @NotNull(message = "面交楼栋不能为空")
        Long meetupBuildingId,
        List<String> aliases,
        @Size(max = 100, message = "交易说明最多 100 字")
        String tradeNote
) {
    public PublishBookRequest {
        title = title == null ? null : title.trim();
        description = blankToNull(description);
        bookKind = bookKind == null ? null : bookKind.trim().toUpperCase();
        edition = blankToNull(edition);
        isbn = blankToNull(isbn);
        grade = grade == null ? null : grade.trim().toUpperCase();
        tradeNote = blankToNull(tradeNote);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
