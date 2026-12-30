package com.socialplatform.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReasonRequest(
        @NotBlank(message = "Ly do la bat buoc")
        @Size(min = 5, max = 500, message = "Ly do phai tu 5 den 500 ky tu")
        String reason
) {
}