package com.stackly.domain.track.dto;

import com.stackly.domain.concept.entity.Concept;
import com.stackly.domain.concept.entity.Difficulty;
import com.stackly.domain.concept.entity.VerificationStatus;

public record ConceptSummaryResponse(
        Long id,
        String title,
        String summary,
        int orderIndex,
        VerificationStatus verificationStatus,
        Difficulty difficulty
) {
    public static ConceptSummaryResponse from(Concept concept) {
        return new ConceptSummaryResponse(
                concept.getId(),
                concept.getTitle(),
                concept.getSummary(),
                concept.getOrderIndex(),
                concept.getVerificationStatus(),
                concept.getDifficulty()
        );
    }
}
