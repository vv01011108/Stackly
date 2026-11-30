package com.stackly.domain.concept.controller;

import com.stackly.domain.concept.dto.ConceptDetailResponse;
import com.stackly.domain.concept.service.ConceptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Concept", description = "레슨 상세 조회 API")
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
}
