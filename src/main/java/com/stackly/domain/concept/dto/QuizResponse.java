package com.stackly.domain.concept.dto;

import com.stackly.domain.quiz.entity.Quiz;

public record QuizResponse(
        Long id,
        String question,
        String answer,
        String explanation,
        Integer relatedStepOrder
) {
    public static QuizResponse from(Quiz quiz) {
        return new QuizResponse(
                quiz.getId(),
                quiz.getQuestion(),
                quiz.getAnswer(),
                quiz.getExplanation(),
                quiz.getRelatedStepOrder()
        );
    }
}
