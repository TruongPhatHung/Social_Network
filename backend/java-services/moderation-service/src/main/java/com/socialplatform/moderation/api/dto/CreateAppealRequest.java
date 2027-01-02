package com.socialplatform.moderation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateAppealRequest(
        @NotNull(message = "actionId khong duoc de trong")
        UUID actionId,

        @NotBlank(message = "Ly do khang cao khong duoc de trong")
        @Size(min = 10, max = 1000, message = "Ly do khang cao phai tu 10 den 1000 ky tu")
        String reason
) {
}
