package com.stackly.domain.track.service;

import com.stackly.domain.concept.repository.ConceptRepository;
import com.stackly.domain.track.dto.ConceptSummaryResponse;
import com.stackly.domain.track.dto.TrackResponse;
import com.stackly.domain.track.dto.UnitCreateRequest;
import com.stackly.domain.track.dto.UnitResponse;
import com.stackly.domain.track.entity.Track;
import com.stackly.domain.track.entity.Unit;
import com.stackly.domain.track.repository.TrackRepository;
import com.stackly.domain.track.repository.UnitRepository;
import com.stackly.global.error.CustomException;
import com.stackly.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrackService {

    private final TrackRepository trackRepository;
    private final UnitRepository unitRepository;
    private final ConceptRepository conceptRepository;

    // 전체 트랙 목록 조회
    public List<TrackResponse> getAllTracks() {
        return trackRepository.findAllByOrderByOrderIndexAsc().stream()
                .map(TrackResponse::from)
                .toList();
    }

    // 특정 트랙의 챕터(Unit) 및 레슨(Concept) 목록 조회
    public List<UnitResponse> getUnitsByTrack(Long trackId) {
        if (!trackRepository.existsById(trackId)) {
            throw new CustomException(ErrorCode.TRACK_NOT_FOUND);        }

        List<Unit> units = unitRepository.findByTrackIdOrderByOrderIndexAsc(trackId);

        return units.stream()
                .map(unit -> {
                    List<ConceptSummaryResponse> concepts = conceptRepository
                            .findByUnitIdOrderByOrderIndexAsc(unit.getId()).stream()
                            .map(ConceptSummaryResponse::from)
                            .toList();
                    return UnitResponse.of(unit, concepts);
                })
                .toList();
    }

    @Transactional
    public Long createUnit(Long trackId, UnitCreateRequest request) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 트랙입니다. id=" + trackId));

        int nextOrder = unitRepository.countByTrackId(trackId) + 1;

        Unit unit = Unit.builder()
                .track(track)
                .title(request.title().trim())
                .description(request.description() != null ? request.description().trim() : "")
                .orderIndex(nextOrder)
                .build();

        return unitRepository.save(unit).getId();
    }
}
