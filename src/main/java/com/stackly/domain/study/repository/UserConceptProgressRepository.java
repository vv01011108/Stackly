package com.stackly.domain.study.repository;

import com.stackly.domain.study.entity.StudyStatus;
import com.stackly.domain.study.entity.UserConceptProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UserConceptProgressRepository extends JpaRepository<UserConceptProgress, Long> {

    // 특정 사용자의 특정 레슨 진도 조회
    Optional<UserConceptProgress> findByUserIdAndConceptId(Long userId, Long conceptId);

    // 메인 화면 '이어서 학습하기'용 (IN_PROGRESS 목록)
    List<UserConceptProgress> findByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, StudyStatus status);

    // @Scheduled '오늘의 복습 큐' 조회용 (nextReviewDate <= 오늘)
    List<UserConceptProgress> findByUserIdAndStatusAndNextReviewDateLessThanEqual(
            Long userId, StudyStatus status, LocalDate targetDate);

    // 스케줄러용: 전체 사용자 기준 오늘 복습 대상 조회
    List<UserConceptProgress> findByStatusAndNextReviewDateLessThanEqual(
            StudyStatus status, LocalDate targetDate);

}
