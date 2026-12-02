package com.stackly.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 400 Bad Request
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "C001", "잘못된 입력값입니다."),

    // 404 Not Found
    TRACK_NOT_FOUND(HttpStatus.NOT_FOUND, "T001", "존재하지 않는 트랙입니다."),
    UNIT_NOT_FOUND(HttpStatus.NOT_FOUND, "U001", "존재하지 않는 유닛입니다."),
    CONCEPT_NOT_FOUND(HttpStatus.NOT_FOUND, "C002", "존재하지 않는 레슨입니다."),
    PROGRESS_NOT_FOUND(HttpStatus.NOT_FOUND, "S001", "학습 기록이 없는 레슨입니다."),

    // 429 Too Many Requests (추후 AI API 호출 제한 대비)
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "A001", "요청 한도를 초과했습니다. 잠시 후 다시 시도해 주세요."),

    // 500 Internal Server Error
    AI_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "A002", "AI 레슨 생성에 실패했습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "G001", "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
