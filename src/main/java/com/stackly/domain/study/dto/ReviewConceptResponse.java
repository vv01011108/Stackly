package com.stackly.domain.study.dto;

import com.stackly.domain.study.entity.UserConceptProgress;

import java.time.LocalDate;

public record ReviewConceptResponse(
        Long conceptId,
        String conceptTitle,
        String conceptSummary,
        String personalMemo,
        int reviewStage,
        LocalDate nextReviewDate,
        boolean bookmarked
) {
    public static ReviewConceptResponse from(UserConceptProgress progress) {
        return new ReviewConceptResponse(
                progress.getConcept().getId(),
                progress.getConcept().getTitle(),
                progress.getConcept().getSummary(),
                progress.getPersonalMemo(),
                progress.getReviewStage(),
                progress.getNextReviewDate(),
                progress.isBookmarked()
        );
    }
}
