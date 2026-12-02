package com.stackly.domain.concept.dto;

import java.util.List;

public record ConceptSuggestResponse(
        List<SuggestionItem> suggestions
) {
    public record SuggestionItem(
            Long matchedUnitId,       // 기존 챕터면 ID, 새 챕터면 null
            String unitTitle,         // 기존 챕터명 또는 제안하는 새 챕터명
            String unitDescription,   // 새 챕터일 때 한 줄 설명 (기존 챕터면 null 가능)
            String title,             // 제안하는 레슨 제목
            String summary            // 레슨 한 줄 요약
    ) {
        public boolean isNewUnit() {
            return matchedUnitId == null;
        }
    }
}