package com.stackly.domain.concept.dto;

import com.stackly.domain.study.entity.StudyStatus;
import com.stackly.domain.study.entity.UserConceptProgress;

import java.time.LocalDate;

public record UserProgressResponse(
        StudyStatus status,
        int lastStepIndex,
        String personalMemo,
        boolean bookmarked,
        LocalDate nextReviewDate
) {
    public static UserProgressResponse from(UserConceptProgress progress) {
        return new UserProgressResponse(
                progress.getStatus(),
                progress.getLastStepIndex(),
                progress.getPersonalMemo(),
                progress.isBookmarked(),
                progress.getNextReviewDate()
        );
    }

    // 아직 한 번도 학습하지 않은 레슨일 때 기본값 반환
    public static UserProgressResponse notStarted() {
        return new UserProgressResponse(
                StudyStatus.NOT_STARTED,
                1,
                null,
                false,
                null
        );
    }
}
