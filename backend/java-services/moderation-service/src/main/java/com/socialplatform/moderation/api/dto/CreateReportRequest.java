package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.ModerationTargetType;
import com.socialplatform.moderation.domain.ReportReasonCode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateReportRequest(
        @NotNull(message = "targetType khong duoc de trong")
        ModerationTargetType targetType,

        @NotNull(message = "targetId khong duoc de trong")
        UUID targetId,

        @NotNull(message = "reasonCode khong duoc de trong")
        ReportReasonCode reasonCode,

        @Size(max = 500, message = "description toi da 500 ky tu")
        String description
) {
}
