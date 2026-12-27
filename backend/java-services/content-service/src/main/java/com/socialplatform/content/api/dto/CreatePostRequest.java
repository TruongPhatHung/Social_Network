package com.socialplatform.content.api.dto;

import com.socialplatform.content.domain.PostVisibility;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreatePostRequest(
        @Size(max = 5000, message = "Nội dung bài viết tối đa 5000 ký tự.")
        String content,
        PostVisibility visibility,
        @Size(max = 10, message = "Tối đa 10 tệp đính kèm cho mỗi bài viết.")
        List<@NotBlank(message = "URL media không được để trống.")
             @Size(max = 1000, message = "URL media tối đa 1000 ký tự.") String> mediaUrls
) {
    @AssertTrue(message = "Bài viết phải có nội dung hoặc ít nhất một tệp media.")
    public boolean isContentOrMediaPresent() {
        boolean hasContent = content != null && !content.isBlank();
        boolean hasMedia = mediaUrls != null && !mediaUrls.isEmpty();
        return hasContent || hasMedia;
    }
}
