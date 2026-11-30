package com.stackly.domain.concept.entity;

import com.stackly.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "concept_steps")
public class ConceptStep extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "concept_id", nullable = false)
    private Concept concept;

    @Column(nullable = false)
    private int stepOrder; // 1, 2, 3, 4, 5

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StepType stepType;

    @Column(nullable = false, length = 150)
    private String title; // 예: "왜 같은 클래스 내부 호출은 롤백이 안 될까?"

    @Column(columnDefinition = "TEXT", nullable = false)
    private String contentMarkdown; // 자세한 설명 본문 (마크다운)

    @Column(columnDefinition = "TEXT")
    private String codeSnippet; // 코드 예시 (없으면 null)

    @Builder
    public ConceptStep(Concept concept, int stepOrder, StepType stepType,
                       String title, String contentMarkdown, String codeSnippet) {
        this.concept = concept;
        this.stepOrder = stepOrder;
        this.stepType = stepType;
        this.title = title;
        this.contentMarkdown = contentMarkdown;
        this.codeSnippet = codeSnippet;
    }
}
