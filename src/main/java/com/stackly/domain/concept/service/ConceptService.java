package com.stackly.domain.concept.service;

import com.stackly.domain.concept.dto.ConceptDetailResponse;
import com.stackly.domain.concept.dto.ConceptStepResponse;
import com.stackly.domain.concept.dto.QuizResponse;
import com.stackly.domain.concept.dto.UserProgressResponse;
import com.stackly.domain.concept.entity.Concept;
import com.stackly.domain.concept.repository.ConceptRepository;
import com.stackly.domain.concept.repository.ConceptStepRepository;
import com.stackly.domain.quiz.repository.QuizRepository;
import com.stackly.domain.study.repository.UserConceptProgressRepository;
import com.stackly.global.error.CustomException;
import com.stackly.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConceptService {
    private final ConceptRepository conceptRepository;
    private final ConceptStepRepository conceptStepRepository;
    private final QuizRepository quizRepository;
    private final UserConceptProgressRepository progressRepository;

    public ConceptDetailResponse getConceptDetail(Long conceptId, Long userId) {
        Concept concept = conceptRepository.findById(conceptId)
                .orElseThrow(() -> new CustomException(ErrorCode.CONCEPT_NOT_FOUND));
        List<ConceptStepResponse> steps = conceptStepRepository
                .findByConceptIdOrderByStepOrderAsc(conceptId).stream()
                .map(ConceptStepResponse::from)
                .toList();

        List<QuizResponse> quizzes = quizRepository
                .findByConceptId(conceptId).stream()
                .map(QuizResponse::from)
                .toList();

        // 진도 기록이 없으면 NOT_STARTED(1번 스텝) 기본값 반환
        UserProgressResponse progress = progressRepository
                .findByUserIdAndConceptId(userId, conceptId)
                .map(UserProgressResponse::from)
                .orElseGet(UserProgressResponse::notStarted);

        return ConceptDetailResponse.of(concept, progress, steps, quizzes);
    }
}
