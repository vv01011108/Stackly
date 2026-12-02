package com.stackly.domain.concept.entity;

public enum Difficulty {
    BEGINNER, INTERMEDIATE, ADVANCED;

    public static Difficulty from(String raw) {
        if (raw == null || raw.isBlank()) return BEGINNER;
        try {
            return Difficulty.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return BEGINNER;
        }
    }
}