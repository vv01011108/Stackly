package com.stackly.domain.study.service;

import com.stackly.domain.concept.dto.UserProgressResponse;
import com.stackly.domain.concept.entity.Concept;
import com.stackly.domain.concept.repository.ConceptRepository;
import com.stackly.domain.study.dto.InProgressConceptResponse;
import com.stackly.domain.study.dto.ReviewConceptResponse;
import com.stackly.domain.study.entity.StudyStatus;
import com.stackly.domain.study.entity.UserConceptProgress;
import com.stackly.domain.study.repository.UserConceptProgressRepository;
import com.stackly.global.error.CustomException;
import com.stackly.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudyService {

    private final UserConceptProgressRepository progressRepository;
    private final ConceptRepository conceptRepository;

    // 1. 이어보기 위치 저장
    @Transactional
    public UserProgressResponse updateProgress(Long userId, Long conceptId, int lastStepIndex) {
        UserConceptProgress progress = getOrCreateProgress(userId, conceptId);
        progress.updateProgress(lastStepIndex);
        return UserProgressResponse.from(progress);
    }

    // 2. 레슨 완료 처리 (내 메모 저장 + 복습 주기 시작)
    @Transactional
    public UserProgressResponse completeStudy(Long userId, Long conceptId, String personalMemo) {
        UserConceptProgress progress = getOrCreateProgress(userId, conceptId);
        progress.complete(personalMemo);
        return UserProgressResponse.from(progress);
    }

    // 3. '이어서 학습하기' 목록 조회
    public List<InProgressConceptResponse> getInProgressConcepts(Long userId) {
        return progressRepository
                .findByUserIdAndStatusOrderByUpdatedAtDesc(userId, StudyStatus.IN_PROGRESS)
                .stream()
                .map(InProgressConceptResponse::from)
                .toList();
    }

    // 진도 행이 없으면 새로 생성해서 저장하고, 있으면 기존 행을 반환
    private UserConceptProgress getOrCreateProgress(Long userId, Long conceptId) {
        return progressRepository.findByUserIdAndConceptId(userId, conceptId)
                .orElseGet(() -> {
                    Concept concept = conceptRepository.findById(conceptId)
                            .orElseThrow(() -> new CustomException(ErrorCode.CONCEPT_NOT_FOUND));                    return progressRepository.save(UserConceptProgress.builder()
                            .userId(userId)
                            .concept(concept)
                            .build());
                });
    }

    // 4. 오늘의 복습 큐 조회 (nextReviewDate <= 오늘)
    public List<ReviewConceptResponse> getTodayReviewQueue(Long userId) {
        return progressRepository
                .findByUserIdAndStatusAndNextReviewDateLessThanEqual(
                        userId, StudyStatus.COMPLETED, LocalDate.now())
                .stream()
                .map(ReviewConceptResponse::from)
                .toList();
    }

    // 5. 복습 결과 반영 (망각 곡선 주기 갱신)
    @Transactional
    public UserProgressResponse submitReviewResult(Long userId, Long conceptId, boolean correct) {
        UserConceptProgress progress = progressRepository.findByUserIdAndConceptId(userId, conceptId)
                .orElseThrow(() -> new CustomException(ErrorCode.PROGRESS_NOT_FOUND));
        progress.recordReviewResult(correct);
        return UserProgressResponse.from(progress);
    }
}
