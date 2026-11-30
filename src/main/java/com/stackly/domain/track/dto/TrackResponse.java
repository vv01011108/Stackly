package com.stackly.domain.track.dto;

import com.stackly.domain.track.entity.Track;

public record TrackResponse (
        Long id,
        String name,
        String description,
        int orderIndex
) {
    public static TrackResponse from(Track track) {
        return new TrackResponse(
                track.getId(),
                track.getName(),
                track.getDescription(),
                track.getOrderIndex()
        );
    }
}
