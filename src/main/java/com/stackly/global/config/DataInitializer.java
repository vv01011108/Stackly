package com.stackly.global.config;

import com.stackly.domain.concept.entity.Concept;
import com.stackly.domain.concept.entity.ConceptStep;
import com.stackly.domain.concept.entity.StepType;
import com.stackly.domain.concept.entity.VerificationStatus;
import com.stackly.domain.concept.repository.ConceptRepository;
import com.stackly.domain.concept.repository.ConceptStepRepository;
import com.stackly.domain.quiz.entity.Quiz;
import com.stackly.domain.quiz.repository.QuizRepository;
import com.stackly.domain.track.entity.Track;
import com.stackly.domain.track.entity.Unit;
import com.stackly.domain.track.repository.TrackRepository;
import com.stackly.domain.track.repository.UnitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final TrackRepository trackRepository;
    private final UnitRepository unitRepository;
    private final ConceptRepository conceptRepository;
    private final ConceptStepRepository conceptStepRepository;
    private final QuizRepository quizRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        // 이미 데이터가 있으면 중복 저장하지 않고 종료
        if (trackRepository.count() > 0) {
            return;
        }

        log.info("초기 시드 데이터 적재를 시작합니다...");
        initSpringBootTrack();
        initCsTrack();
        log.info("초기 시드 데이터 적재가 완료되었습니다.");
    }

    private void initSpringBootTrack() {
        Track springTrack = trackRepository.save(Track.builder()
                .name("Spring Boot")
                .description("실무 백엔드 개발에 필수적인 스프링 핵심 원리와 JPA를 학습합니다.")
                .orderIndex(1)
                .build());

        Unit txUnit = unitRepository.save(Unit.builder()
                .track(springTrack)
                .title("트랜잭션과 AOP")
                .description("데이터 정합성을 지키는 트랜잭션과 프록시 동작 원리를 이해합니다.")
                .orderIndex(1)
                .build());

        Concept txConcept = conceptRepository.save(Concept.builder()
                .unit(txUnit)
                .title("@Transactional 동작 원리")
                .summary("작업이 중간에 실패하면 전부 되돌려 데이터 정합성을 지키는 선언적 트랜잭션")
                .orderIndex(1)
                .sourceUrl("https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative.html")
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());

        conceptStepRepository.saveAll(List.of(
                ConceptStep.builder()
                        .concept(txConcept).stepOrder(1).stepType(StepType.ANALOGY)
                        .title("계좌이체로 이해하는 트랜잭션")
                        .contentMarkdown("A 계좌에서 10만 원을 출금하고 B 계좌에 입금하는 도중 에러가 나면 어떻게 될까요? "
                                + "돈이 공중분해되지 않도록 **전부 성공하거나, 아예 안 한 것처럼 되돌리는(Rollback) 안전장치**가 트랜잭션입니다.")
                        .build(),
                ConceptStep.builder()
                        .concept(txConcept).stepOrder(2).stepType(StepType.BEFORE_CODE)
                        .title("어노테이션이 없을 때의 문제")
                        .contentMarkdown("각 쿼리가 개별 커밋되어, 두 번째 작업에서 예외가 발생해도 첫 번째 출금이 취소되지 않습니다.")
                        .codeSnippet("""
                                public void transfer(Long fromId, Long toId, int amount) {
                                    accountRepository.withdraw(fromId, amount); // DB에 즉시 반영됨
                                    if (true) throw new RuntimeException("네트워크 오류!");
                                    accountRepository.deposit(toId, amount);    // 실행 안 됨 -> 돈 증발
                                }
                                """)
                        .build(),
                ConceptStep.builder()
                        .concept(txConcept).stepOrder(3).stepType(StepType.AFTER_CODE)
                        .title("@Transactional 적용하기")
                        .contentMarkdown("메서드에 `@Transactional`을 붙이면 예외 발생 시 이전 DB 작업까지 모두 자동 롤백됩니다. "
                                + "조회 전용 메서드에는 `readOnly = true`를 붙여 성능을 최적화할 수 있습니다.")
                        .codeSnippet("""
                                @Transactional
                                public void transfer(Long fromId, Long toId, int amount) {
                                    accountRepository.withdraw(fromId, amount);
                                    if (true) throw new RuntimeException("네트워크 오류!");
                                    accountRepository.deposit(toId, amount);
                                }
                                """)
                        .build(),
                ConceptStep.builder()
                        .concept(txConcept).stepOrder(4).stepType(StepType.PRINCIPLE)
                        .title("내부 동작 원리: Spring AOP 프록시")
                        .contentMarkdown("스프링은 `@Transactional`이 붙은 빈을 감싸는 **프록시 객체**를 생성합니다. "
                                + "외부에서 메서드를 호출하면 프록시가 먼저 트랜잭션을 시작하고, 실제 메서드 실행 후 정상 종료되면 커밋, 예외가 나면 롤백합니다.")
                        .build(),
                ConceptStep.builder()
                        .concept(txConcept).stepOrder(5).stepType(StepType.PITFALL)
                        .title("자주 하는 실수: 내부 호출과 Checked Exception")
                        .contentMarkdown("1. **같은 클래스 내부 호출(Self-Invocation):** 프록시를 거치지 않고 `this.method()`를 직접 호출하므로 트랜잭션이 적용되지 않습니다.\n"
                                + "2. **Checked Exception:** 기본적으로 `RuntimeException`과 `Error`만 롤백됩니다. Checked Exception도 롤백하려면 `rollbackFor = Exception.class`를 명시해야 합니다.")
                        .build()
        ));

        quizRepository.save(Quiz.builder()
                .concept(txConcept)
                .question("같은 클래스 내부에서 @Transactional이 붙은 다른 메서드를 직접 호출할 때 트랜잭션이 적용되지 않는 이유는 무엇인가요?")
                .answer("스프링 AOP 프록시 객체를 거치지 않고 대상 객체(this)의 메서드를 직접 호출하기 때문입니다.")
                .explanation("@Transactional은 외부에서 프록시 객체를 통해 호출될 때만 트랜잭션 시작/커밋/롤백 로직이 개입합니다.")
                .relatedStepOrder(5)
                .build());
    }

    private void initCsTrack() {
        Track csTrack = trackRepository.save(Track.builder()
                .name("CS 기초")
                .description("운영체제, 네트워크, 데이터베이스 등 탄탄한 컴퓨터 공학 기본기를 다집니다.")
                .orderIndex(2)
                .build());

        Unit osUnit = unitRepository.save(Unit.builder()
                .track(csTrack)
                .title("운영체제 핵심")
                .description("프로세스, 스레드, 메모리 관리와 동기화 개념을 학습합니다.")
                .orderIndex(1)
                .build());

        Concept processConcept = conceptRepository.save(Concept.builder()
                .unit(osUnit)
                .title("프로세스 vs 스레드")
                .summary("독립된 메모리 공간을 갖는 프로세스와, 자원을 공유하며 실행되는 스레드의 차이")
                .orderIndex(1)
                .sourceUrl("Operating System Concepts (공룡책) - Chapter 3 & 4")
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());

        conceptStepRepository.saveAll(List.of(
                ConceptStep.builder()
                        .concept(processConcept).stepOrder(1).stepType(StepType.ANALOGY)
                        .title("공장과 작업자로 이해하기")
                        .contentMarkdown("**프로세스**는 독립된 건물과 자원을 가진 '공장'이고, **스레드**는 그 공장 안에서 재료(메모리)를 함께 쓰며 일하는 '작업자'입니다.")
                        .build(),
                ConceptStep.builder()
                        .concept(processConcept).stepOrder(2).stepType(StepType.PRINCIPLE)
                        .title("메모리 영역 공유 차이")
                        .contentMarkdown("프로세스끼리는 Code, Data, Heap, Stack 영역을 완전히 따로 씁니다. "
                                + "반면 같은 프로세스 안의 스레드들은 **Stack만 따로 쓰고 Code, Data, Heap을 공유**합니다.")
                        .build(),
                ConceptStep.builder()
                        .concept(processConcept).stepOrder(3).stepType(StepType.PITFALL)
                        .title("자주 하는 실수: 멀티 스레드의 동시성 문제")
                        .contentMarkdown("스레드는 Heap 메모리를 공유하므로 통신이 빠르지만, 여러 스레드가 동시에 같은 변수를 수정하면 값이 꼬이는 **경쟁 상태(Race Condition)**가 발생합니다. "
                                + "또한 한 스레드에서 치명적 오류가 나면 프로세스 전체가 종료될 수 있습니다.")
                        .build()
        ));

        quizRepository.save(Quiz.builder()
                .concept(processConcept)
                .question("같은 프로세스 내의 스레드들이 서로 공유하지 않고 각자 독립적으로 가지는 메모리 영역은 무엇인가요?")
                .answer("Stack (스택) 영역")
                .explanation("스레드는 독립적인 함수 호출 흐름을 유지해야 하므로 Stack(및 PC 레지스터)을 각자 할당받고, Code/Data/Heap은 공유합니다.")
                .relatedStepOrder(2)
                .build());
    }
}
