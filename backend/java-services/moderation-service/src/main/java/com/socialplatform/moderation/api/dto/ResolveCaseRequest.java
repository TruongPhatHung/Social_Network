package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.ModerationDecision;
import com.socialplatform.moderation.domain.ReportReasonCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveCaseRequest(
        @NotNull(message = "decision khong duoc de trong")
        ModerationDecision decision,

        ReportReasonCode reasonCode,

        @NotBlank(message = "note/ly do xu ly khong duoc de trong")
        @Size(max = 1000, message = "note toi da 1000 ky tu")
        String note,

        Integer durationHours
) {
}
