package com.stackly.domain.concept.entity;

import com.stackly.domain.track.entity.Unit;
import com.stackly.global.common.BaseTimeEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "concepts")
public class Concept extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unit_id", nullable = false)
    private Unit unit;

    @Column(nullable = false, length = 100)
    private String title; // 예: "@Transactional 동작 원리"

    @Column(nullable = false, length = 300)
    private String summary; // 한 줄 핵심 요약

    @Column(nullable = false)
    private int orderIndex; // 챕터(Unit) 내 레슨

    @Column(length = 500)
    private String sourceUrl; // 참고한 공식 문서 URL 또는 검색 키워드

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VerificationStatus verificationStatus;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Difficulty difficulty;

    @Builder
    public Concept(Unit unit, String title, String summary, int orderIndex,
                   String sourceUrl, VerificationStatus verificationStatus, Difficulty difficulty) {
        this.unit = unit;
        this.title = title;
        this.summary = summary;
        this.orderIndex = orderIndex;
        this.sourceUrl = sourceUrl;
        this.verificationStatus = (verificationStatus != null)
                ? verificationStatus
                : VerificationStatus.AI_DRAFT;
        this.difficulty = (difficulty != null)
                ? difficulty
                : Difficulty.BEGINNER;
    }

    // 검증 완료 처리용 도메인 메서드
    public void markAsVerified(String sourceUrl) {
        this.verificationStatus = VerificationStatus.VERIFIED;
        if (sourceUrl != null && !sourceUrl.isBlank()) {
            this.sourceUrl = sourceUrl;
        }
    }

    public void verify() {
        this.verificationStatus = VerificationStatus.VERIFIED;
    }
}
