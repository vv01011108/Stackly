package com.stackly.domain.study.dto;

import com.stackly.domain.study.entity.UserConceptProgress;

import java.time.LocalDateTime;

public record InProgressConceptResponse(
        Long conceptId,
        String conceptTitle,
        int lastStepIndex,
        LocalDateTime lastStudiedAt
) {
    public static InProgressConceptResponse from(UserConceptProgress progress) {
        return new InProgressConceptResponse(
                progress.getConcept().getId(),
                progress.getConcept().getTitle(),
                progress.getLastStepIndex(),
                progress.getUpdatedAt()
        );
    }
}
