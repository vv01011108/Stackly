package com.stackly.domain.track.dto;

import com.stackly.domain.track.entity.Unit;

import java.util.List;

public record UnitResponse(
        Long id,
        String title,
        String description,
        int orderIndex,
        List<ConceptSummaryResponse> concepts
) {
    public static UnitResponse of(Unit unit, List<ConceptSummaryResponse> concepts) {
        return new UnitResponse(
                unit.getId(),
                unit.getTitle(),
                unit.getDescription(),
                unit.getOrderIndex(),
                concepts
        );
    }
}
