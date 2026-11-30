package com.stackly.domain.concept.dto;

import com.stackly.domain.concept.entity.ConceptStep;
import com.stackly.domain.concept.entity.StepType;

public record ConceptStepResponse(
        Long id,
        int stepOrder,
        StepType stepType,
        String title,
        String contentMarkdown,
        String codeSnippet
) {
    public static ConceptStepResponse from(ConceptStep step) {
        return new ConceptStepResponse(
                step.getId(),
                step.getStepOrder(),
                step.getStepType(),
                step.getTitle(),
                step.getContentMarkdown(),
                step.getCodeSnippet()
        );
    }
}
