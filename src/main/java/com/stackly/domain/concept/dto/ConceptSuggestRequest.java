package com.stackly.domain.concept.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ConceptSuggestRequest(
        @NotNull(message = "트랙 ID는 필수입니다.")
        Long trackId,
        @NotBlank(message = "학습할 키워드는 필수입니다.")
        String keyword,
        String difficulty,
        List<String> excludeTitles
) {
    public List<String> safeExcludeTitles() {
        return excludeTitles != null ? excludeTitles : List.of();
    }

    public String safeDifficulty() {
        return (difficulty != null && !difficulty.isBlank()) ? difficulty : "BEGINNER";
    }
}