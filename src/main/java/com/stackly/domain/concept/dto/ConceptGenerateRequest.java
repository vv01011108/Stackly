package com.stackly.domain.concept.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ConceptGenerateRequest(
        @NotNull(message = "트랙 ID는 필수입니다.")
        Long trackId,
        Long matchedUnitId,
        String newUnitTitle,
        String newUnitDescription,
        @NotBlank(message = "학습할 주제는 필수입니다.")
        String keyword,
        String difficulty
) {
        public String safeDifficulty() {
                return (difficulty != null && !difficulty.isBlank()) ? difficulty : "BEGINNER";
        }
}