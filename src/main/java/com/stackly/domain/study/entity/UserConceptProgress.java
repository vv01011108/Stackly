package com.stackly.domain.study.entity;

import com.stackly.domain.concept.entity.Concept;
import com.stackly.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "user_concept_progress",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_concept",
                        columnNames = {"user_id", "concept_id"}
                )
        }
)
public class UserConceptProgress extends BaseTimeEntity {

    private static final int[] REVIEW_INTERVALS = {1, 3, 7, 14, 30}; // 망각 주기

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId; // 초기엔 단일 사용자(예: 1L)로 시작, 추후 User 엔티티 연동

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "concept_id", nullable = false)
    private Concept concept;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudyStatus status;

    @Column(nullable = false)
    private int lastStepIndex; // 마지막으로 읽은 스텝 번호 (이어보기용)

    @Column(columnDefinition = "TEXT")
    private String personalMemo; // 내가 이해한 말로 한 줄 정리

    @Column(nullable = false)
    private int reviewStage; // 복습 단계 (0: 1일, 1: 3일, 2: 7일, 3: 14일, 4: 30일)

    private LocalDate nextReviewDate; // 다음 복습 예정일 (@Scheduled 조회 기준)

    @Column(nullable = false)
    private boolean bookmarked; // 다시 보기 북마크 여부

    @Builder
    public UserConceptProgress(Long userId, Concept concept) {
        this.userId = userId;
        this.concept = concept;
        this.status = StudyStatus.NOT_STARTED;
        this.lastStepIndex = 1;
        this.reviewStage = 0;
        this.bookmarked = false;
    }

    // 1. 스텝 이동 시 이어보기 위치 저장
    public void updateProgress(int stepIndex) {
        this.lastStepIndex = stepIndex;
        if (this.status == StudyStatus.NOT_STARTED) {
            this.status = StudyStatus.IN_PROGRESS;
        }
    }

    // 2. 레슨 완료 처리 (복습 주기 시작)
    public void complete(String personalMemo) {
        this.status = StudyStatus.COMPLETED;
        this.personalMemo = personalMemo;
        this.reviewStage = 0;
        this.nextReviewDate = LocalDate.now().plusDays(REVIEW_INTERVALS[0]); // 1일 뒤 첫 복습
    }

    // 3. 복습 퀴즈 결과에 따른 동적 주기 갱신 (망각 곡선)
    public void recordReviewResult(boolean isCorrect) {
        if (isCorrect) {
            this.reviewStage = Math.min(this.reviewStage + 1, REVIEW_INTERVALS.length - 1);
        } else {
            this.reviewStage = 0; // 틀리면 1일 주기로 초기화
        }
        this.nextReviewDate = LocalDate.now().plusDays(REVIEW_INTERVALS[this.reviewStage]);
    }

    // 4. 내 메모 수정
    public void updateMemo(String personalMemo) {
        this.personalMemo = personalMemo;
    }

    // 5. 북마크 토글 (북마크 시 내일 바로 복습 큐에 노출)
    public void toggleBookmark() {
        this.bookmarked = !this.bookmarked;
        if (this.bookmarked) {
            this.nextReviewDate = LocalDate.now().plusDays(1);
        }
    }
}
