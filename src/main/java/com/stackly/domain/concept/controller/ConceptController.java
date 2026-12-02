package com.stackly.domain.concept.controller;

import com.stackly.domain.concept.dto.ConceptDetailResponse;
import com.stackly.domain.concept.dto.ConceptGenerateRequest;
import com.stackly.domain.concept.dto.ConceptGenerateResponse;
import com.stackly.domain.concept.dto.ConceptSuggestRequest;
import com.stackly.domain.concept.dto.ConceptSuggestResponse;
import com.stackly.domain.concept.service.ConceptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Concept", description = "레슨 조회 및 AI 생성/검증 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/concepts")
public class ConceptController {

    private final ConceptService conceptService;

    @Operation(summary = "레슨 상세 조회", description = "레슨의 단계별 스텝 카드, 확인 퀴즈, 현재 사용자의 이어보기 진도를 함께 반환합니다.")
    @GetMapping("/{conceptId}")
    public ResponseEntity<ConceptDetailResponse> getConceptDetail(
            @PathVariable Long conceptId,
            @RequestParam(defaultValue = "1") Long userId
    ) {
        return ResponseEntity.ok(conceptService.getConceptDetail(conceptId, userId));
    }

    @Operation(summary = "학습 후보 추천", description = "입력한 키워드를 바탕으로 기존 챕터 또는 새 챕터 기준의 레슨 후보 4~5개를 제안합니다.")
    @PostMapping("/suggest")
    public ResponseEntity<ConceptSuggestResponse> suggestConcepts(
            @Valid @RequestBody ConceptSuggestRequest request
    ) {
        return ResponseEntity.ok(conceptService.suggestConcepts(request));
    }

    @Operation(summary = "AI 레슨 생성", description = "선택된 주제와 챕터 정보를 바탕으로 5단계 스텝과 확인 퀴즈가 포함된 레슨 초안을 생성합니다.")
    @PostMapping("/generate")
    public ResponseEntity<ConceptGenerateResponse> generateConcept(
            @Valid @RequestBody ConceptGenerateRequest request
    ) {
        Long conceptId = conceptService.generateConcept(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ConceptGenerateResponse(conceptId));
    }

    @Operation(summary = "레슨 검증 완료", description = "AI 초안(AI_DRAFT) 상태의 레슨을 검증 완료(VERIFIED) 상태로 변경합니다.")
    @PatchMapping("/{conceptId}/verify")
    public ResponseEntity<Void> verifyConcept(@PathVariable Long conceptId) {
        conceptService.verifyConcept(conceptId);
        return ResponseEntity.noContent().build();
    }
}