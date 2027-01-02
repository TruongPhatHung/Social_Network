package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.ReportReasonCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProactiveTakedownRequest(
        @NotNull(message = "reasonCode khong duoc de trong")
        ReportReasonCode reasonCode,

        @NotBlank(message = "reason khong duoc de trong")
        @Size(max = 1000, message = "reason toi da 1000 ky tu")
        String reason,

        Boolean hideOnly
) {
}
