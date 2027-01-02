package com.socialplatform.moderation.domain;

public enum ReportReasonCode {
    SPAM,
    HARASSMENT,
    HATE_SPEECH,
    NUDITY,
    VIOLENCE,
    MISINFORMATION,
    COPYRIGHT,
    OTHER;

    public CasePriority defaultPriority() {
        return switch (this) {
            case VIOLENCE, NUDITY, HATE_SPEECH -> CasePriority.HIGH;
            case HARASSMENT, MISINFORMATION, COPYRIGHT -> CasePriority.MEDIUM;
            case SPAM, OTHER -> CasePriority.LOW;
        };
    }
}
