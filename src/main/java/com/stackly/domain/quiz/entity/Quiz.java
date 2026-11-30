package com.stackly.domain.quiz.entity;

import com.stackly.domain.concept.entity.Concept;
import com.stackly.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "quizzes")
public class Quiz extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "concept_id", nullable = false)
    private Concept concept;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String question; // 단답형/개념 확인 질문

    @Column(nullable = false, length = 500)
    private String answer; // 모범 답안

    @Column(columnDefinition = "TEXT", nullable = false)
    private String explanation; // 정답 해설

    private Integer relatedStepOrder; // 오답 시 바로 복귀할 스텝 번호 (예: 4 또는 5)

    @Builder
    public Quiz(Concept concept, String question, String answer,
                String explanation, Integer relatedStepOrder) {
        this.concept = concept;
        this.question = question;
        this.answer = answer;
        this.explanation = explanation;
        this.relatedStepOrder = relatedStepOrder;
    }
}
