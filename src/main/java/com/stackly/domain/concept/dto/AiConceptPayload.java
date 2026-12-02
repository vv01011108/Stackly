package com.stackly.domain.concept.dto;

import java.util.List;

public record AiConceptPayload(
        String title,
        String summary,
        List<StepPayload> steps,
        List<QuizPayload> quizzes
) {
    public record StepPayload(
            int stepOrder,
            String stepType,
            String title,
            String contentMarkdown,
            String codeSnippet
    ) {}

    public record QuizPayload(
            String question,
            String answer,
            String explanation
    ) {}
}