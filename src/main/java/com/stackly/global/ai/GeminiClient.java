package com.stackly.global.ai;

import com.stackly.domain.concept.dto.AiConceptPayload;
import com.stackly.domain.concept.dto.ConceptSuggestResponse;
import com.stackly.domain.track.entity.Unit;
import com.stackly.global.error.CustomException;
import com.stackly.global.error.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final List<String> models;

    public GeminiClient(
            ObjectMapper objectMapper,
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.models:gemini-3.8-flash,gemini-4-hydrogen,gemini-3.1-flash-lite}") List<String> models
    ) {
        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        List<String> cleanedModels = (models == null) ? List.of() : models.stream()
                                                                    .map(String::trim)
                                                                    .filter(s -> !s.isBlank())
                                                                    .toList();
        this.models = cleanedModels.isEmpty()
                ? List.of("gemini-3.8-flash", "gemini-4-hydrogen", "gemini-3.1-flash-lite")
                : cleanedModels;
    }

    private String resolveDifficultyGuide(String difficulty) {
        String normalized = difficulty != null ? difficulty.toUpperCase() : "INTERMEDIATE";
        return switch (normalized) {
            case "BEGINNER" -> """
                    [초급 - 완전 입문자 눈높이]
- 대상: 이 개념을 오늘 처음 들어본 코딩 입문자.
- 핵심 질문: "이게 도대체 뭘까?", "왜 필요할까?", "안 쓰면 어떤 일이 생길까?" 위주로만 다뤄라.
- 절대 금지: 내부 구현 원리, 프록시/바이트코드, 성능 튜닝, 동시성/락 심화, 복잡한 아키텍처 용어는 절대 쓰지 마라.
- 설명 방식: 전문 용어가 나오면 반드시 일상생활 비유(은행 송금, 식당 주문, 도서관 대출 등)로 먼저 풀어서 설명해라.
- 코드 예제: 5~10줄 이내의 아주 단순한 기본 사용법만 보여주고, 초보자가 헷갈리지 않게 핵심 줄마다 쉬운 한글 주석을 달아라.
- 제목/톤: 딱딱한 논문체 대신 "~가 뭘까?", "~를 왜 쓸까?", "가장 먼저 알아야 할 ~"처럼 친근하고 부담 없는 주제를 뽑아라.
                    """;
            case "ADVANCED" -> """
                    [고급 - 시니어/심화 관점]
- 대상: 기본 사용법은 이미 익숙하고 내부 구조와 트러블슈팅을 깊게 파고 싶은 개발자.
- 핵심 내용: 내부 아키텍처, 동작 메커니즘, 성능 병목과 최적화, 동시성 이슈, 실무 장애 사례 및 트레이드오프 중심으로 작성해라.
                    """;
            default -> """
                    [중급 - 신입~주니어 백엔드 개발자 관점]
- 대상: 기본 개념은 알지만 실무 적용과 동작 원리를 정리하고 싶은 개발자.
- 핵심 내용: 핵심 동작 원리, 실무에서 자주 쓰는 옵션과 패턴, 흔히 겪는 실수와 해결 방법 중심으로 작성해라.
                    """;
        };
    }

    public ConceptSuggestResponse suggestConcepts(
            String trackName,
            List<Unit> existingUnits,
            String keyword,
            String difficulty,
            List<String> excludeTitles
    ) {
        String unitListText = existingUnits.isEmpty()
                ? "(없음)"
                : existingUnits.stream()
                  .map(u -> String.format("- id: %d | 제목: %s | 설명: %s",
                          u.getId(), u.getTitle(), u.getDescription() != null ? u.getDescription() : ""))
                  .collect(Collectors.joining("\n"));

        String excludeText = excludeTitles.isEmpty()
                ? "(없음)"
                : String.join(", ", excludeTitles);

        String difficultyGuide = resolveDifficultyGuide(difficulty);

        String prompt = """
                너는 백엔드 CS 및 Spring Boot 학습 플랫폼의 커리큘럼 설계자다.
                트랙: %s
                사용자 입력 키워드: %s
                요청 난이도: %s

                [현재 트랙의 기존 챕터 목록]
                %s

                [제외할 레슨 제목 (이미 제안했거나 존재하는 항목)]
                %s

                [규칙]
1. 요청 난이도 가이드를 엄격하게 지켜서 구체적인 레슨 후보를 4~5개 제안해라.
                   (예: 초급이면 '트랜잭션이 왜 필요할까? (은행 송금 비유)', '가장 기본적인 @Transactional 붙이기'처럼 입문자용 주제로만 구성)
2. 제외할 레슨 제목과 중복되거나 거의 같은 주제는 피해서 새로운 관점의 후보를 제안해라.
3. 기존 챕터에 자연스럽게 속하는 후보는 matchedUnitId에 해당 챕터 id 숫자를 넣고 unitTitle에 기존 챕터 제목을 적어라.
4. 기존 챕터에 어울리지 않으면 matchedUnitId는 null로 두고, 간결한 새 챕터명(unitTitle)과 한 줄 설명(unitDescription)을 작성해라.
                
                [응답 JSON 형식]
                반드시 순수 JSON 객체만 반환해라. (마크다운 코드블록 금지)
                {
                  "suggestions": [
                    {
                      "matchedUnitId": 1 또는 null,
                      "unitTitle": "챕터 제목",
                      "unitDescription": "새 챕터 한 줄 설명 또는 null",
                      "title": "구체적인 레슨 제목",
                      "summary": "레슨 한 줄 요약"
                    }
                  ]
                }
                """.formatted(trackName, keyword, difficultyGuide, unitListText, excludeText);

        return callGemini(prompt, ConceptSuggestResponse.class);
    }

    public AiConceptPayload generateConcept(String trackName, String unitTitle, String keyword, String difficulty) {
        String difficultyGuide = resolveDifficultyGuide(difficulty);

        String prompt = """
                너는 백엔드 CS 및 Spring Boot 학습 플랫폼의 기술 강사다.
                트랙: %s
                챕터: %s
                레슨 주제: %s
                목표 난이도: %s

                [작성 규칙]
- 목표 난이도 가이드를 절대 어기지 마라.
- 초급인 경우: 한 스텝당 3~4문장 이내로 짧고 쉽게 쓰고, 1번 스텝은 반드시 일상 비유로 시작해라. 전문 용어를 그냥 던지지 말고 괄호 안에 쉬운 뜻을 덧붙여라.
                
                [응답 JSON 형식]
                반드시 순수 JSON 객체만 반환해라. (마크다운 코드블록 금지)
                {
                  "title": "레슨 제목",
                  "summary": "레슨 한 줄 요약",
                  "steps": [
                    {
                      "stepOrder": 1,
                      "stepType": "CONCEPT",
                      "title": "스텝 제목",
                      "contentMarkdown": "설명 본문",
                      "codeSnippet": "코드 예제 (없으면 null)"
                    }
                  ],
                  "quizzes": [
                    {
                      "question": "확인 퀴즈 질문",
                      "answer": "정답",
                      "explanation": "해설"
                    }
                  ]
                }
                (steps는 5단계, quizzes는 2개로 구성해라.)
                """.formatted(trackName, unitTitle, keyword, difficultyGuide);

        return callGemini(prompt, AiConceptPayload.class);
    }

    private String cleanJsonText(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed.trim();
    }

    private <T> T callGemini(String prompt, Class<T> responseType) {
        if (apiKey.isBlank()) {
            log.error("Gemini API 키가 비어 있습니다. gemini.api-key 설정을 확인하세요.");
            throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
        }

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                ),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json"
                )
        );

        String rawResponse = null;
        int maxRetries = 1; // 모델당 최대 2회 시도 (실패 시 다음 모델로 빠르게 폴백)

        for (String currentModel : models) {
            boolean fallbackToNext = false;

            for (int attempt = 0; attempt <= maxRetries; attempt++) {
                try {
                    rawResponse = restClient.post()
                            .uri("/v1beta/models/{model}:generateContent", currentModel)
                            .header("x-goog-api-key", apiKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(requestBody)
                            .retrieve()
                            .body(String.class);
                    break;
                } catch (org.springframework.web.client.HttpServerErrorException.ServiceUnavailable
                         | HttpClientErrorException.TooManyRequests e) {
                    log.warn("Gemini API 일시 오류 status={} (시도 {}/{}): model={}",
                            e.getStatusCode(), attempt + 1, maxRetries + 1, currentModel);
                    if (attempt == maxRetries) {
                        log.warn("Gemini API 재시도 소진, 다음 모델로 폴백: model={}", currentModel);
                        fallbackToNext = true;
                        break;
                    }
                    try {
                        Thread.sleep(1000L * (attempt + 1));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("Gemini API 재시도 대기 중 인터럽트 발생", ie);
                        throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
                    }
                } catch (HttpClientErrorException e) {
                    log.error("Gemini API 클라이언트 오류 status={}, model={}, body={}",
                            e.getStatusCode(), currentModel, e.getResponseBodyAsString(), e);
                    throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
                } catch (RestClientResponseException e) {
                    log.error("Gemini API 응답 오류 status={}, model={}, body={}",
                            e.getStatusCode(), currentModel, e.getResponseBodyAsString(), e);
                    throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
                } catch (Exception e) {
                    log.error("Gemini API 호출 중 예외 발생: model={}", currentModel, e);
                    throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
                }
            }

            if (rawResponse != null) {
                break; // 성공 시 모델 루프 종료
            }
            if (!fallbackToNext) {
                break;
            }
        }

        if (rawResponse == null) {
            log.error("모든 Gemini 모델 호출 실패: models={}", models);
            throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
        }

        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                log.error("Gemini 응답에 candidates가 없습니다: rawResponse={}", rawResponse);
                throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
            }

            String jsonText = candidates.get(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asString("");

            String cleaned = cleanJsonText(jsonText);
            if (cleaned.isBlank()) {
                log.error("Gemini 응답 본문 텍스트가 비어 있습니다: rawResponse={}", rawResponse);
                throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
            }

            return objectMapper.readValue(cleaned, responseType);
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Gemini 응답 JSON 파싱 실패: type={}, rawResponse={}", responseType.getSimpleName(), rawResponse, e);
            throw new CustomException(ErrorCode.AI_GENERATION_FAILED);
        }
    }
}