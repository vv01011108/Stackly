package com.stackly.domain.study.scheduler;

import com.stackly.domain.study.entity.StudyStatus;
import com.stackly.domain.study.entity.UserConceptProgress;
import com.stackly.domain.study.repository.UserConceptProgressRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewScheduler {

    private final UserConceptProgressRepository progressRepository;

    // 매일 오전 9시 (한국 시간) 실행
    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Seoul")
    @Transactional(readOnly = true)
    public void checkDailyReviewTargets() {
        LocalDate today = LocalDate.now();
        List<UserConceptProgress> targets = progressRepository
                .findByStatusAndNextReviewDateLessThanEqual(StudyStatus.COMPLETED, today);

        if (targets.isEmpty()) {
            log.info("[복습 배치] {} 기준 오늘 복습 대상이 없습니다.", today);
            return;
        }

        log.info("[복습 배치] {} 기준 총 {}건의 복습 대상이 준비되었습니다.", today, targets.size());
        // 추후 Discord 웹훅이나 이메일 알림 연동 시 이 위치에서 발송 로직 호출
    }
}
