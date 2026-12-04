# Stackly

> **AI 기반 백엔드 CS·Spring Boot 맞춤형 학습 플랫폼**  
> 사용자가 입력한 키워드와 난이도에 맞춰 Google Gemini AI가 커리큘럼(레슨 후보)을 추천하고, 단계별 학습 콘텐츠와 확인 퀴즈를 자동 생성해 주는 개인 학습 플랫폼입니다.

<br>

## 🔗 배포 링크

- **Frontend:** https://stackly-web-gfa9.onrender.com
- **Backend API:** https://stackly-api-v2.onrender.com

> ⚠️ Render 무료 티어 환경에서 운영 중이므로, 유휴 상태 이후 첫 접속 시 서버 기동(Cold Start)에 30~50초 정도 소요될 수 있습니다.

<br>

## 🛠 기술 스택

| 구분 | 기술 |
| :--- | :--- |
| **Backend** | Java, Spring Boot, Spring Data JPA, RestClient |
| **AI** | Google Gemini API (Multi-Model Fallback) |
| **Frontend** | HTML, CSS, JavaScript (Vanilla) |
| **Infra / Deploy** | Render (Web Service, Static Site) |

<br>

## ✨ 주요 기능

### 1. 트랙·챕터·레슨 기반 학습 관리
- **Track → Unit(챕터) → Concept(레슨)** 계층 구조로 백엔드 CS 및 Spring Boot 학습 콘텐츠를 체계적으로 관리합니다.
- 각 레슨은 5단계 학습 스텝(개념 설명 + 코드 예제)과 2개의 확인 퀴즈로 구성됩니다.

### 2. 난이도별 맞춤형 AI 레슨 후보 추천 (`suggestConcepts`)
- 사용자가 학습 키워드와 난이도(`BEGINNER`, `INTERMEDIATE`, `ADVANCED`)를 입력하면 4~5개의 구체적인 레슨 후보를 제안합니다.
- 기존 챕터 목록과 중복 제외 제목을 프롬프트에 반영하여, 기존 챕터에 자연스럽게 매칭(`matchedUnitId`)하거나 새로운 챕터를 제안합니다.

### 3. AI 레슨 본문 및 퀴즈 자동 생성 (`generateConcept`)
- 선택한 후보를 기반으로 난이도 가이드에 맞춘 학습 콘텐츠를 순수 JSON 형태로 생성하고 파싱합니다.
    - **초급(BEGINNER):** 일상생활 비유 중심, 짧은 문장, 핵심 줄 한글 주석이 포함된 기초 코드
    - **중급(INTERMEDIATE):** 핵심 동작 원리, 실무 옵션·패턴, 흔한 실수와 해결 방법
    - **고급(ADVANCED):** 내부 아키텍처, 성능 병목·최적화, 동시성 이슈 및 실무 트레이드오프

### 4. 외부 AI API 장애 대응 (Multi-Model Fallback)
- 특정 모델의 일시적 트래픽 과부하(`503 Service Unavailable`) 또는 할당량 초과(`429 Too Many Requests`) 발생 시 재시도 후 예비 모델로 자동 전환합니다.
- 환경변수(`GEMINI_MODELS`)를 통해 코드 수정 없이 모델 우선순위를 유연하게 변경할 수 있습니다.

### 5. 반응형 UI
- 데스크톱과 모바일(iOS 등) 환경 모두에서 새 레슨 생성 모달과 학습 화면이 깨지지 않도록 반응형 레이아웃을 적용했습니다.

<br>

## 🔥 트러블슈팅

### 1. Gemini API 고수요(503) 장애 대응 및 멀티 모델 폴백 도입
- **문제:** 단일 Gemini 모델 호출 시 트래픽 스파이크로 인해 `503 Service Unavailable`이 반복 발생하며 재시도 소진 후 레슨 생성이 실패(`A002`)함.
- **해결:** `GeminiClient`에 단일 모델 재시도 바깥으로 모델 리스트(`gemini-4-hydrogen`, `gemini-3.1-flash-lite`, `gemini-3.8-flash`)를 순회하는 폴백 루프를 구현. `503`·`429` 발생 시 다음 예비 모델로 자동 전환되도록 개선하고, `GEMINI_MODELS` 환경변수로 우선순위를 제어할 수 있게 구성하여 가용성을 확보함.

<br>

## ⚙️ 환경 변수 설정

로컬 실행 및 배포 시 아래 환경 변수가 필요합니다.

```properties
GEMINI_API_KEY=your_gemini_api_key
GEMINI_MODELS=gemini-4-hydrogen,gemini-3.1-flash-lite,gemini-3.8-flash