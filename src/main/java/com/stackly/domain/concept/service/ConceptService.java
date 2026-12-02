package com.stackly.domain.concept.service;

import com.stackly.domain.concept.dto.*;
import com.stackly.domain.concept.entity.*;
import com.stackly.domain.concept.repository.ConceptRepository;
import com.stackly.domain.concept.repository.ConceptStepRepository;
import com.stackly.domain.quiz.entity.Quiz;
import com.stackly.domain.quiz.repository.QuizRepository;
import com.stackly.domain.study.repository.UserConceptProgressRepository;
import com.stackly.domain.track.entity.Track;
import com.stackly.domain.track.entity.Unit;
import com.stackly.domain.track.repository.TrackRepository;
import com.stackly.domain.track.repository.UnitRepository;
import com.stackly.global.ai.GeminiClient;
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
    private final UnitRepository unitRepository;
    private final GeminiClient geminiClient;
    private final TrackRepository trackRepository;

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

    public ConceptSuggestResponse suggestConcepts(ConceptSuggestRequest request) {
        Track track = trackRepository.findById(request.trackId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 트랙입니다. id=" + request.trackId()));

        List<Unit> existingUnits = unitRepository.findByTrackIdOrderByOrderIndexAsc(track.getId());

        return geminiClient.suggestConcepts(
                track.getName(),
                existingUnits,
                request.keyword().trim(),
                request.safeDifficulty(),
                request.safeExcludeTitles()
        );
    }

    @Transactional
    public Long generateConcept(ConceptGenerateRequest request) {
        Track track = trackRepository.findById(request.trackId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 트랙입니다. id=" + request.trackId()));

        Unit targetUnit = resolveConfirmedUnit(track, request);

        AiConceptPayload payload = geminiClient.generateConcept(
                track.getName(),
                targetUnit.getTitle(),
                request.keyword().trim(),
                request.safeDifficulty()
        );

        int nextOrder = conceptRepository.countByUnitId(targetUnit.getId()) + 1;
        Concept concept = Concept.builder()
                .unit(targetUnit)
                .title(payload.title())
                .summary(payload.summary())
                .orderIndex(nextOrder)
                .sourceUrl(null)
                .verificationStatus(VerificationStatus.AI_DRAFT)
                .difficulty(Difficulty.from(request.safeDifficulty()))
                .build();
        conceptRepository.save(concept);

        for (AiConceptPayload.StepPayload step : payload.steps()) {
            conceptStepRepository.save(new ConceptStep(
                    concept,
                    step.stepOrder(),
                    parseStepType(step.stepType()),
                    step.title(),
                    step.contentMarkdown(),
                    step.codeSnippet()
            ));
        }

        for (AiConceptPayload.QuizPayload quiz : payload.quizzes()) {
            quizRepository.save(Quiz.builder()
                    .concept(concept)
                    .question(quiz.question())
                    .answer(quiz.answer())
                    .explanation(quiz.explanation() != null ? quiz.explanation() : "")
                    .relatedStepOrder(null)
                    .build());
        }

        return concept.getId();
    }

    private Unit resolveConfirmedUnit(Track track, ConceptGenerateRequest request) {
        if (request.matchedUnitId() != null) {
            return unitRepository.findById(request.matchedUnitId())
                    .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 챕터입니다. id=" + request.matchedUnitId()));
        }

        int nextOrder = unitRepository.countByTrackId(track.getId()) + 1;
        String title = (request.newUnitTitle() != null && !request.newUnitTitle().isBlank())
                ? request.newUnitTitle().trim()
                : request.keyword().trim();
        String desc = (request.newUnitDescription() != null)
                ? request.newUnitDescription().trim()
                : "";

        Unit newUnit = Unit.builder()
                .track(track)
                .title(title)
                .description(desc)
                .orderIndex(nextOrder)
                .build();

        return unitRepository.save(newUnit);
    }

    @Transactional
    public void verifyConcept(Long conceptId) {
        Concept concept = conceptRepository.findById(conceptId)
                .orElseThrow(() -> new CustomException(ErrorCode.CONCEPT_NOT_FOUND));
        concept.verify();
    }

    private StepType parseStepType(String raw) {
        try {
            return StepType.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            return StepType.values()[0]; // AI가 잘못된 값을 주면 첫 번째 Enum으로 안전하게 폴백
        }
    }
}