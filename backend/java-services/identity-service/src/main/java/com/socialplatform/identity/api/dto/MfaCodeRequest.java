package com.socialplatform.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MfaCodeRequest(
        @NotBlank(message = "Ma xac thuc khong duoc de trong")
        @Size(max = 32)
        String code
) {
}