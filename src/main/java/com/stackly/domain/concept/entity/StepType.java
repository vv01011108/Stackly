package com.stackly.domain.concept.entity;

public enum StepType {
    ANALOGY,     // 1. 도입 & 쉬운 비유
    BEFORE_CODE, // 2. 문제 상황 (Before 코드)
    AFTER_CODE,  // 3. 해결 방법 (After 코드)
    PRINCIPLE,   // 4. 내부 동작 원리
    PITFALL      // 5. 자주 하는 실수 (함정)
}