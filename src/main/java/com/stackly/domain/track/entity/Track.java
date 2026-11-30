package com.stackly.domain.track.entity;

import com.stackly.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "tracks")
public class Track extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name; // 예: "Spring boot", "CS 기초"

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private int orderIndex; // 화면에 보여줄 트랙 순서

    @OneToMany(mappedBy = "track")
    private List<Unit> units = new ArrayList<>();

    @Builder
    public Track(String name, String description, int orderIndex) {
        this.name = name;
        this.description = description;
        this.orderIndex = orderIndex;
    }
}