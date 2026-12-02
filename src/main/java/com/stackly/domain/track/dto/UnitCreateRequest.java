package com.stackly.domain.track.dto;

import jakarta.validation.constraints.NotBlank;

public record UnitCreateRequest(
        @NotBlank(message = "챕터 제목은 필수입니다.")
        String title,
        String description
) {}
