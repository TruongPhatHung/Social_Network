package com.socialplatform.content.api.dto;

import com.socialplatform.content.domain.PostVisibility;
import jakarta.validation.constraints.Size;

public record UpdatePostRequest(
        @Size(min = 1, max = 5000, message = "Nội dung bài viết phải từ 1 đến 5000 ký tự.")
        String content,
        PostVisibility visibility
) {
}
