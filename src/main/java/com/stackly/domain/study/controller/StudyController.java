package com.stackly.domain.study.controller;

import com.stackly.domain.concept.dto.UserProgressResponse;
import com.stackly.domain.study.dto.*;
import com.stackly.domain.study.service.StudyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Study", description = "학습 진도(이어보기) 및 레슨 완료 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/studies")
public class StudyController {

    private final StudyService studyService;

    @Operation(summary = "이어보기 위치 저장", description = "현재 읽고 있는 스텝 번호를 저장하고 상태를 IN_PROGRESS로 변경합니다.")
    @PatchMapping("/{conceptId}/progress")
    public ResponseEntity<UserProgressResponse> updateProgress(
            @PathVariable Long conceptId,
            @RequestParam(defaultValue = "1") Long userId,
            @RequestBody UpdateProgressRequest request
    ) {
        return ResponseEntity.ok(studyService.updateProgress(userId, conceptId, request.lastStepIndex()));
    }

    @Operation(summary = "레슨 완료 처리", description = "내 한 줄 메모를 저장하고 상태를 COMPLETED로 바꾸며, 1일 뒤 첫 복습일을 설정합니다.")
    @PostMapping("/{conceptId}/complete")
    public ResponseEntity<UserProgressResponse> completeStudy(
            @PathVariable Long conceptId,
            @RequestParam(defaultValue = "1") Long userId,
            @RequestBody CompleteStudyRequest request
    ) {
        return ResponseEntity.ok(studyService.completeStudy(userId, conceptId, request.personalMemo()));
    }

    @Operation(summary = "이어서 학습하기 목록 조회", description = "현재 진행 중(IN_PROGRESS)인 레슨 목록을 최근 학습순으로 반환합니다.")
    @GetMapping("/in-progress")
    public ResponseEntity<List<InProgressConceptResponse>> getInProgressConcepts(
            @RequestParam(defaultValue = "1") Long userId
    ) {
        return ResponseEntity.ok(studyService.getInProgressConcepts(userId));
    }

    @Operation(summary = "오늘의 복습 큐 조회", description = "복습 예정일이 오늘이거나 지난 완료 레슨 목록을 반환합니다.")
    @GetMapping("/reviews/today")
    public ResponseEntity<List<ReviewConceptResponse>> getTodayReviewQueue(
            @RequestParam(defaultValue = "1") Long userId
    ) {
        return ResponseEntity.ok(studyService.getTodayReviewQueue(userId));
    }

    @Operation(summary = "복습 결과 반영", description = "정답이면 다음 복습 주기(1→3→7→14→30일)로 연장하고, 오답이면 1일 주기로 초기화합니다.")
    @PostMapping("/{conceptId}/review")
    public ResponseEntity<UserProgressResponse> submitReviewResult(
            @PathVariable Long conceptId,
            @RequestParam(defaultValue = "1") Long userId,
            @RequestBody ReviewResultRequest request
    ) {
        return ResponseEntity.ok(studyService.submitReviewResult(userId, conceptId, request.correct()));
    }
}
