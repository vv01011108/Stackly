package com.stackly.domain.concept.dto;

import com.stackly.domain.concept.entity.Concept;
import com.stackly.domain.concept.entity.VerificationStatus;

import java.util.List;

public record ConceptDetailResponse(
        Long id,
        String title,
        String summary,
        String sourceUrl,
        VerificationStatus verificationStatus,
        UserProgressResponse progress,
        List<ConceptStepResponse> steps,
        List<QuizResponse> quizzes
) {
    public static ConceptDetailResponse of(
            Concept concept,
            UserProgressResponse progress,
            List<ConceptStepResponse> steps,
            List<QuizResponse> quizzes
    ) {
        return new ConceptDetailResponse(
                concept.getId(),
                concept.getTitle(),
                concept.getSummary(),
                concept.getSourceUrl(),
                concept.getVerificationStatus(),
                progress,
                steps,
                quizzes
        );
    }
}
