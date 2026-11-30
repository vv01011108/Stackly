const isLocal = window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1";
const API_BASE = isLocal
    ? "http://localhost:8080/api"
    : "https://https://stackly-bz3u.onrender.com/api";const USER_ID = 1;

// 상태 관리
let currentLesson = null;
let currentStepIdx = 0; // 0-based 배열 인덱스 (API는 1-based stepOrder 사용)

// DOM 요소
const views = {
    home: document.getElementById("view-home"),
    lesson: document.getElementById("view-lesson"),
    review: document.getElementById("view-review")
};

// 공통 Fetch 헬퍼
async function apiFetch(path, options = {}) {
    const res = await fetch(`${API_BASE}${path}`, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    if (!res.ok) {
        const err = await res.json().catch(() => ({ message: "요청에 실패했습니다." }));
        throw new Error(err.message || `HTTP ${res.status}`);
    }
    return res.json();
}

// 화면 전환
function showView(viewName) {
    Object.entries(views).forEach(([name, el]) => {
        el.classList.toggle("hidden", name !== viewName);
    });
    document.querySelectorAll(".nav-btn").forEach(btn => {
        btn.classList.toggle("active", btn.dataset.view === viewName);
    });
}

// 1. 초기 로딩
async function init() {
    bindEvents();
    await Promise.all([loadInProgress(), loadTracks(), loadReviewCount()]);
}

function bindEvents() {
    document.getElementById("btn-home").addEventListener("click", () => goHome());
    document.getElementById("btn-back").addEventListener("click", () => goHome());

    document.querySelectorAll(".nav-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            if (btn.dataset.view === "home") goHome();
            if (btn.dataset.view === "review") openReviewView();
        });
    });

    document.getElementById("btn-prev-step").addEventListener("click", () => moveStep(-1));
    document.getElementById("btn-next-step").addEventListener("click", () => moveStep(1));

    document.getElementById("btn-toggle-answer").addEventListener("click", () => {
        document.getElementById("quiz-answer-box").classList.toggle("hidden");
    });

    document.getElementById("btn-complete-lesson").addEventListener("click", completeCurrentLesson);
}

async function goHome() {
    showView("home");
    await Promise.all([loadInProgress(), loadReviewCount()]);
}

// 2. 이어서 학습하기 목록
async function loadInProgress() {
    const list = await apiFetch(`/studies/in-progress?userId=${USER_ID}`);
    const section = document.getElementById("in-progress-section");
    const container = document.getElementById("in-progress-list");

    if (list.length === 0) {
        section.classList.add("hidden");
        return;
    }

    section.classList.remove("hidden");
    container.innerHTML = list.map(item => `
        <div class="mini-card" data-id="${item.conceptId}">
            <strong>${item.conceptTitle}</strong>
            <p class="muted">Step ${item.lastStepIndex}부터 이어보기</p>
        </div>
    `).join("");

    container.querySelectorAll(".mini-card").forEach(card => {
        card.addEventListener("click", () => openLesson(Number(card.dataset.id)));
    });
}

// 3. 트랙 & 커리큘럼 조회
async function loadTracks() {
    const tracks = await apiFetch("/tracks");
    const container = document.getElementById("track-list");

    container.innerHTML = tracks.map((track, idx) => `
        <button class="track-tab ${idx === 0 ? "active" : ""}" data-id="${track.id}">
            ${track.name}
        </button>
    `).join("");

    container.querySelectorAll(".track-tab").forEach(tab => {
        tab.addEventListener("click", () => {
            container.querySelectorAll(".track-tab").forEach(t => t.classList.remove("active"));
            tab.classList.add("active");
            loadUnits(Number(tab.dataset.id));
        });
    });

    if (tracks.length > 0) {
        await loadUnits(tracks[0].id);
    }
}

async function loadUnits(trackId) {
    const units = await apiFetch(`/tracks/${trackId}/units`);
    const container = document.getElementById("unit-list");

    container.innerHTML = units.map(unit => `
        <div class="unit-card">
            <h3>${unit.title}</h3>
            <p class="muted">${unit.description || ""}</p>
            ${unit.concepts.map(c => `
                <div class="concept-item" data-id="${c.id}">
                    <div>
                        <strong>${c.title}</strong>
                        <p class="muted">${c.summary || ""}</p>
                    </div>
                    <span class="status-pill">${c.verificationStatus}</span>
                </div>
            `).join("")}
        </div>
    `).join("");

    container.querySelectorAll(".concept-item").forEach(item => {
        item.addEventListener("click", () => openLesson(Number(item.dataset.id)));
    });
}

// 4. 레슨 상세 열기 & 스텝 렌더링
async function openLesson(conceptId) {
    currentLesson = await apiFetch(`/concepts/${conceptId}?userId=${USER_ID}`);
    const savedStep = currentLesson.progress.lastStepIndex || 1;
    currentStepIdx = Math.min(Math.max(savedStep - 1, 0), currentLesson.steps.length - 1);

    document.getElementById("lesson-title").textContent = currentLesson.title;
    document.getElementById("lesson-summary").textContent = currentLesson.summary || "";
    document.getElementById("lesson-status").textContent = currentLesson.progress.status;
    document.getElementById("personal-memo").value = currentLesson.progress.personalMemo || "";
    document.getElementById("quiz-answer-box").classList.add("hidden");

    // 퀴즈 세팅
    const quiz = currentLesson.quizzes[0];
    if (quiz) {
        document.getElementById("quiz-question").textContent = quiz.question;
        document.getElementById("quiz-answer").textContent = quiz.answer;
        document.getElementById("quiz-explanation").textContent = quiz.explanation || "";
    }

    renderStep();
    showView("lesson");
}

function renderStep() {
    const steps = currentLesson.steps;
    const step = steps[currentStepIdx];
    const total = steps.length;

    document.getElementById("step-progress-bar").style.width = `${((currentStepIdx + 1) / total) * 100}%`;
    document.getElementById("step-counter").textContent = `Step ${currentStepIdx + 1} / ${total}`;
    document.getElementById("step-type-badge").textContent = step.stepType;
    document.getElementById("step-title").textContent = step.title;
    document.getElementById("step-content").textContent = step.contentMarkdown;

    const codeWrap = document.getElementById("step-code-wrap");
    if (step.codeSnippet) {
        codeWrap.classList.remove("hidden");
        document.getElementById("step-code").textContent = step.codeSnippet;
    } else {
        codeWrap.classList.add("hidden");
    }

    document.getElementById("btn-prev-step").disabled = currentStepIdx === 0;
    document.getElementById("btn-next-step").disabled = currentStepIdx === total - 1;

    // 마지막 스텝에서만 퀴즈 & 완료 박스 표시
    const quizBox = document.getElementById("quiz-complete-box");
    quizBox.classList.toggle("hidden", currentStepIdx !== total - 1);
}

async function moveStep(delta) {
    const nextIdx = currentStepIdx + delta;
    if (nextIdx < 0 || nextIdx >= currentLesson.steps.length) return;

    currentStepIdx = nextIdx;
    renderStep();

    // 이어보기 위치 백엔드 자동 저장
    await apiFetch(`/studies/${currentLesson.id}/progress?userId=${USER_ID}`, {
        method: "PATCH",
        body: JSON.stringify({ lastStepIndex: currentStepIdx + 1 })
    });
}

async function completeCurrentLesson() {
    const memo = document.getElementById("personal-memo").value.trim();
    const res = await apiFetch(`/studies/${currentLesson.id}/complete?userId=${USER_ID}`, {
        method: "POST",
        body: JSON.stringify({ personalMemo: memo })
    });
    alert(`학습 완료! 다음 복습 예정일: ${res.nextReviewDate}`);
    await goHome();
}

// 5. 오늘의 복습 큐
async function loadReviewCount() {
    const list = await apiFetch(`/studies/reviews/today?userId=${USER_ID}`);
    const badge = document.getElementById("review-badge");
    badge.textContent = list.length;
    badge.classList.toggle("hidden", list.length === 0);
}

async function openReviewView() {
    showView("review");
    const list = await apiFetch(`/studies/reviews/today?userId=${USER_ID}`);
    const container = document.getElementById("review-list");

    if (list.length === 0) {
        container.innerHTML = `<p class="muted" style="margin-top:20px;">오늘 복습할 레슨이 없습니다.</p>`;
        return;
    }

    container.innerHTML = list.map(item => `
        <div class="review-card">
            <h3>${item.conceptTitle}</h3>
            <p class="muted">복습 단계: ${item.reviewStage}단계 · 예정일: ${item.nextReviewDate}</p>
            ${item.personalMemo ? `<p style="margin-top:8px;">📝 내 메모: ${item.personalMemo}</p>` : ""}
            <div class="review-actions">
                <button class="btn btn-primary btn-sm" onclick="submitReview(${item.conceptId}, true)">기억남 (주기 연장)</button>
                <button class="btn btn-danger btn-sm" onclick="submitReview(${item.conceptId}, false)">헷갈림 (내일 다시)</button>
                <button class="btn btn-secondary btn-sm" onclick="openLesson(${item.conceptId})">레슨 다시 보기</button>
            </div>
        </div>
    `).join("");
}

window.submitReview = async function(conceptId, correct) {
    const res = await apiFetch(`/studies/${conceptId}/review?userId=${USER_ID}`, {
        method: "POST",
        body: JSON.stringify({ correct })
    });
    alert(`복습 기록 완료! 다음 복습일: ${res.nextReviewDate}`);
    await Promise.all([openReviewView(), loadReviewCount()]);
};

init();

// PWA 서비스 워커 등록
if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
        navigator.serviceWorker.register("./sw.js")
            .then(() => console.log("Stackly Service Worker 등록 완료"))
            .catch((err) => console.warn("Service Worker 등록 실패:", err));
    });
}