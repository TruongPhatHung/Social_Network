package com.socialplatform.moderation.domain;

public enum CasePriority {
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    CRITICAL(4);

    private final int weight;

    CasePriority(int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public static CasePriority max(CasePriority a, CasePriority b) {
        return a.weight >= b.weight ? a : b;
    }
}
