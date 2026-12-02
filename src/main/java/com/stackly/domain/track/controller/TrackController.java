package com.stackly.domain.track.controller;

import com.stackly.domain.track.dto.TrackResponse;
import com.stackly.domain.track.dto.UnitCreateRequest;
import com.stackly.domain.track.dto.UnitCreateResponse;
import com.stackly.domain.track.dto.UnitResponse;
import com.stackly.domain.track.service.TrackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Track", description = "트랙 및 커리큘럼 조회 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tracks")
public class TrackController {

    private final TrackService trackService;

    @Operation(summary = "전체 트랙 목록 조회", description = "Spring Boot, CS 기초 등 전체 학습 트랙 목록을 순서대로 반환합니다.")
    @GetMapping
    public ResponseEntity<List<TrackResponse>> getAllTracks() {
        return ResponseEntity.ok(trackService.getAllTracks());
    }

    @Operation(summary = "트랙별 챕터 및 레슨 목록 조회", description = "특정 트랙에 속한 챕터(Unit)와 하위 레슨(Concept) 요약 목록을 반환합니다.")
    @GetMapping("/{trackId}/units")
    public ResponseEntity<List<UnitResponse>> getUnitsByTrack(@PathVariable Long trackId) {
        return ResponseEntity.ok(trackService.getUnitsByTrack(trackId));
    }

    @PostMapping("/{trackId}/units")
    public ResponseEntity<UnitCreateResponse> createUnit(
            @PathVariable Long trackId,
            @Valid @RequestBody UnitCreateRequest request
    ) {
        Long unitId = trackService.createUnit(trackId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UnitCreateResponse(unitId));
    }
}
