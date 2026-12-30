package com.socialplatform.identity.domain;

public enum AccountRole {
    MEMBER(0),
    MODERATOR(10),
    ADMIN(20),
    SUPER_ADMIN(30);

    private final int level;

    AccountRole(int level) {
        this.level = level;
    }

    public int level() {
        return level;
    }

    public boolean isStaff() {
        return this != MEMBER;
    }

    public boolean isHigherThan(AccountRole other) {
        return this.level > other.level;
    }
}