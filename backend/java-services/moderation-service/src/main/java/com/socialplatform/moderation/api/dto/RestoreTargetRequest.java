package com.socialplatform.moderation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestoreTargetRequest(
        @NotBlank(message = "reason khong duoc de trong")
        @Size(max = 1000, message = "reason toi da 1000 ky tu")
        String reason
) {
}
