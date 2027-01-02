package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.AppealDecision;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewAppealRequest(
        @NotNull(message = "decision khong duoc de trong (APPROVED hoac REJECTED)")
        AppealDecision decision,

        @NotBlank(message = "reviewNote khong duoc de trong")
        @Size(min = 5, max = 1000, message = "reviewNote phai tu 5 den 1000 ky tu")
        String reviewNote
) {
}
