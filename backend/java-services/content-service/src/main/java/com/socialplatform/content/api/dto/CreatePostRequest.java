package com.socialplatform.content.api.dto;

import com.socialplatform.content.domain.PostVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(
        @NotBlank(message = "Nội dung bài viết không được để trống.")
        @Size(max = 5000, message = "Nội dung bài viết tối đa 5000 ký tự.")
        String content,
        PostVisibility visibility
) {
}
