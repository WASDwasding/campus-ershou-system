package com.campus.ershou.book.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InspectBookRequest(
        @NotBlank(message = "抽检说明不能为空")
        @Size(min = 2, max = 100, message = "抽检说明为 2–100 字")
        String note
) {
    public InspectBookRequest {
        note = note == null ? null : note.trim();
    }
}
