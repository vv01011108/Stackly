package com.stackly.domain.track.entity;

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
@Table(name = "units")
public class Unit extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "track_id", nullable = false)
    private Track track;

    @Column(nullable = false, length = 100)
    private String title; // 예: "트랜잭션과 AOP", "운영체제"

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private int orderIndex; // 트랙 내 챕터 순서

    @Builder
    public Unit(Track track, String title, String description, int orderIndex) {
        this.track = track;
        this.title = title;
        this.description = description;
        this.orderIndex = orderIndex;
    }
}
