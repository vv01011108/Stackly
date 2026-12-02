const isLocal = window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1";
const API_BASE = isLocal
    ? "http://localhost:8080/api"
    : "https://stackly-api-v2.onrender.com/api";
const USER_ID = 1;

// 상태 관리
let currentTrackId = null;
let currentTrackName = "";
let currentLesson = null;
let currentStepIdx = 0;
let currentSuggestions = [];
let excludedTitles = [];
let selectedDifficulty = "BEGINNER";
let quizSelfCheck = {};
let isModalBusy = false;
let toastTimer = null;

const views = {
    home: document.getElementById("view-home"),
    lesson: document.getElementById("view-lesson"),
    review: document.getElementById("view-review")
};

async function apiFetch(path, options = {}) {
    const res = await fetch(`${API_BASE}${path}`, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    if (!res.ok) {
        const err = await res.json().catch(() => ({ message: "요청에 실패했습니다." }));
        throw new Error(err.message || `HTTP ${res.status}`);
    }
    if (res.status === 204) return null;
    return res.json();
}

function showToast(message) {
    const toast = document.getElementById("toast");
    toast.textContent = message;
    toast.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.add("hidden"), 2600);
}

function getDifficultyMeta(level) {
    if (level === "BEGINNER") return { label: "초급", cls: "level-beginner" };
    if (level === "INTERMEDIATE") return { label: "중급", cls: "level-intermediate" };
    if (level === "ADVANCED") return { label: "고급", cls: "level-advanced" };
    return null;
}

function renderDifficultyChipHtml(level) {
    const meta = getDifficultyMeta(level);
    if (!meta) return "";
    return `<span class="badge-chip ${meta.cls}">${meta.label}</span>`;
}

function showView(viewName) {
    Object.entries(views).forEach(([name, el]) => {
        el.classList.toggle("hidden", name !== viewName);
    });

    const isLessonView = viewName === "lesson";
    document.getElementById("app-header").classList.toggle("hidden", isLessonView);
    document.getElementById("bottom-nav").classList.toggle("hidden", isLessonView);

    document.querySelectorAll(".bottom-nav-btn").forEach(btn => {
        btn.classList.toggle("active", btn.dataset.view === viewName);
    });

    window.scrollTo({ top: 0, behavior: "instant" });
}

async function init() {
    bindEvents();
    await Promise.all([loadInProgress(), loadTracks(), loadReviewCount()]);
}

function bindEvents() {
    document.getElementById("btn-home").addEventListener("click", () => goHome());
    document.getElementById("btn-back").addEventListener("click", () => goHome());

    document.querySelectorAll(".bottom-nav-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            if (btn.dataset.view === "home") goHome();
            if (btn.dataset.view === "review") openReviewView();
        });
    });

    document.getElementById("btn-prev-step").addEventListener("click", () => moveStep(-1));
    document.getElementById("btn-next-step").addEventListener("click", () => moveStep(1));
    document.getElementById("btn-complete-lesson").addEventListener("click", completeCurrentLesson);
    document.getElementById("btn-verify-concept").addEventListener("click", verifyCurrentLesson);

    document.getElementById("btn-open-generate").addEventListener("click", openGenerateModal);
    document.getElementById("btn-close-modal").addEventListener("click", closeGenerateModal);
    document.getElementById("generate-modal").addEventListener("click", (e) => {
        if (e.target.id === "generate-modal") closeGenerateModal();
    });

    document.querySelectorAll(".difficulty-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            if (isModalBusy || btn.dataset.level === selectedDifficulty) return;
            document.querySelectorAll(".difficulty-btn").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            selectedDifficulty = btn.dataset.level;
            excludedTitles = [];

            if (document.getElementById("input-keyword").value.trim()) {
                fetchSuggestions();
            }
        });
    });

    document.getElementById("generate-form").addEventListener("submit", (e) => {
        e.preventDefault();
        excludedTitles = [];
        fetchSuggestions();
    });

    document.getElementById("btn-more-suggestions").addEventListener("click", () => {
        fetchSuggestions();
    });
}

async function goHome() {
    showView("home");
    const tasks = [loadInProgress(), loadReviewCount()];
    if (currentTrackId) tasks.push(loadUnits(currentTrackId));
    await Promise.all(tasks);
}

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
            <span class="mini-step-pill">Step ${item.lastStepIndex} 이어풀기 →</span>
        </div>
    `).join("");

    container.querySelectorAll(".mini-card").forEach(card => {
        card.addEventListener("click", () => openLesson(Number(card.dataset.id)));
    });
}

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
            currentTrackName = tab.textContent.trim();
            loadUnits(Number(tab.dataset.id));
        });
    });

    if (tracks.length > 0) {
        currentTrackName = tracks[0].name;
        await loadUnits(tracks[0].id);
    }
}

async function loadUnits(trackId) {
    currentTrackId = trackId;
    const units = await apiFetch(`/tracks/${trackId}/units`);
    const container = document.getElementById("unit-list");

    container.innerHTML = units.map(unit => {
        const total = unit.concepts.length;
        const verifiedCount = unit.concepts.filter(c => c.verificationStatus === "VERIFIED").length;
        const pct = total > 0 ? Math.round((verifiedCount / total) * 100) : 0;

        return `
            <div class="unit-card">
                <div class="unit-header">
                    <div class="unit-header-top">
                        <h3>${unit.title}</h3>
                        <span class="unit-progress-text">${verifiedCount}/${total}</span>
                    </div>
                    ${unit.description ? `<p>${unit.description}</p>` : ""}
                    <div class="unit-meter">
                        <div class="unit-meter-fill" style="width:${pct}%"></div>
                    </div>
                </div>
                ${unit.concepts.map((c, idx) => {
            const isVerified = c.verificationStatus === "VERIFIED";
            return `
                        <div class="concept-item" data-id="${c.id}">
                            <div class="concept-main">
                                <span class="stage-node ${isVerified ? "done" : ""}">
                                    ${isVerified ? "✓" : idx + 1}
                                </span>
                                <div class="concept-text">
                                    <strong>${c.title}</strong>
                                    <p class="muted">${c.summary || ""}</p>
                                </div>
                            </div>
                            <div class="badge-group">
                                ${renderDifficultyChipHtml(c.difficulty)}
                                ${!isVerified ? `<span class="badge-chip draft">초안</span>` : ""}
                            </div>
                        </div>
                    `;
        }).join("")}
            </div>
        `;
    }).join("");

    container.querySelectorAll(".concept-item").forEach(item => {
        item.addEventListener("click", () => openLesson(Number(item.dataset.id)));
    });
}

function openGenerateModal() {
    if (!currentTrackId) return;
    currentSuggestions = [];
    excludedTitles = [];
    document.getElementById("modal-track-name").textContent =
        `${currentTrackName} · 챕터 자동 분류`;
    document.getElementById("input-keyword").value = "";
    document.getElementById("generate-status").classList.add("hidden");
    document.getElementById("suggestion-section").classList.add("hidden");
    document.getElementById("suggestion-list").innerHTML = "";
    document.getElementById("generate-modal").classList.remove("hidden");
    document.getElementById("input-keyword").focus();
}

function closeGenerateModal() {
    if (isModalBusy) return;
    document.getElementById("generate-modal").classList.add("hidden");
}

function setModalBusy(busy, statusText = "") {
    isModalBusy = busy;
    document.getElementById("input-keyword").disabled = busy;
    document.getElementById("btn-submit-suggest").disabled = busy;
    document.getElementById("btn-more-suggestions").disabled = busy;
    document.querySelectorAll(".difficulty-btn").forEach(btn => {
        btn.disabled = busy;
    });
    document.querySelectorAll(".suggestion-item").forEach(btn => {
        btn.disabled = busy;
    });

    const statusEl = document.getElementById("generate-status");
    if (statusText) {
        statusEl.textContent = statusText;
        statusEl.classList.remove("hidden");
    } else {
        statusEl.classList.add("hidden");
    }
}

async function fetchSuggestions() {
    const keyword = document.getElementById("input-keyword").value.trim();
    if (!keyword || !currentTrackId || isModalBusy) return;

    setModalBusy(true, "맞춤 주제를 고르는 중...");

    try {
        const res = await apiFetch("/concepts/suggest", {
            method: "POST",
            body: JSON.stringify({
                trackId: currentTrackId,
                keyword,
                difficulty: selectedDifficulty,
                excludeTitles: excludedTitles
            })
        });

        currentSuggestions = res.suggestions || [];
        currentSuggestions.forEach(item => {
            if (item.title && !excludedTitles.includes(item.title)) {
                excludedTitles.push(item.title);
            }
        });

        renderSuggestions(currentSuggestions);
        setModalBusy(false);
    } catch (err) {
        setModalBusy(false, err.message || "후보를 불러오지 못했습니다. 다시 시도해 주세요.");
    }
}

function renderSuggestions(list) {
    const section = document.getElementById("suggestion-section");
    const container = document.getElementById("suggestion-list");

    if (list.length === 0) {
        section.classList.add("hidden");
        return;
    }

    container.innerHTML = list.map((item, idx) => {
        const isNew = item.matchedUnitId === null;
        return `
            <button type="button" class="suggestion-item" data-idx="${idx}">
                <div class="suggestion-top">
                    <span class="unit-tag ${isNew ? "new-unit" : ""}">
                        ${isNew ? "새 챕터" : "기존 챕터"} · ${item.unitTitle}
                    </span>
                </div>
                <strong class="suggestion-title">${item.title}</strong>
                <p class="suggestion-summary">${item.summary || ""}</p>
            </button>
        `;
    }).join("");

    container.querySelectorAll(".suggestion-item").forEach(btn => {
        btn.addEventListener("click", () => {
            const selected = currentSuggestions[Number(btn.dataset.idx)];
            if (selected) generateFromSuggestion(selected);
        });
    });

    section.classList.remove("hidden");
}

async function generateFromSuggestion(item) {
    if (isModalBusy) return;
    setModalBusy(true, `"${item.title}" 카드를 만드는 중...`);

    const stepTimer = setTimeout(() => {
        document.getElementById("generate-status").textContent = "코드 예제와 퀴즈를 다듬는 중...";
    }, 2200);

    try {
        const res = await apiFetch("/concepts/generate", {
            method: "POST",
            body: JSON.stringify({
                trackId: currentTrackId,
                matchedUnitId: item.matchedUnitId,
                newUnitTitle: item.matchedUnitId === null ? item.unitTitle : null,
                newUnitDescription: item.matchedUnitId === null ? item.unitDescription : null,
                keyword: item.title,
                difficulty: selectedDifficulty
            })
        });
        clearTimeout(stepTimer);
        isModalBusy = false;
        document.getElementById("generate-modal").classList.add("hidden");
        showToast("새 레슨이 준비되었습니다.");
        await openLesson(res.conceptId);
    } catch (err) {
        clearTimeout(stepTimer);
        setModalBusy(false, err.message || "레슨 생성에 실패했습니다. 다시 시도해 주세요.");
    }
}

async function openLesson(conceptId) {
    currentLesson = await apiFetch(`/concepts/${conceptId}?userId=${USER_ID}`);
    quizSelfCheck = {};

    const savedStep = currentLesson.progress.lastStepIndex || 1;
    currentStepIdx = Math.min(Math.max(savedStep - 1, 0), currentLesson.steps.length - 1);

    document.getElementById("lesson-title").textContent = currentLesson.title;
    document.getElementById("lesson-summary").textContent = currentLesson.summary || "";
    document.getElementById("lesson-status").textContent = currentLesson.progress.status;
    document.getElementById("personal-memo").value = currentLesson.progress.personalMemo || "";

    const diffBadge = document.getElementById("lesson-difficulty-badge");
    const diffMeta = getDifficultyMeta(currentLesson.difficulty);
    if (diffMeta) {
        diffBadge.textContent = diffMeta.label;
        diffBadge.className = `badge-chip ${diffMeta.cls}`;
        diffBadge.classList.remove("hidden");
    } else {
        diffBadge.className = "badge-chip hidden";
    }

    renderVerificationState(currentLesson.verificationStatus);
    renderQuizzes(currentLesson.quizzes || []);
    renderStep();
    showView("lesson");
}

function renderVerificationState(status) {
    const banner = document.getElementById("verify-banner");
    const badge = document.getElementById("lesson-verify-badge");
    const isDraft = status === "AI_DRAFT";

    banner.classList.toggle("hidden", !isDraft);
    if (isDraft) {
        badge.textContent = "초안";
        badge.className = "badge-chip draft";
        badge.classList.remove("hidden");
    } else {
        badge.className = "badge-chip hidden";
    }
}

async function verifyCurrentLesson() {
    if (!currentLesson) return;
    const btn = document.getElementById("btn-verify-concept");
    btn.disabled = true;
    btn.textContent = "처리 중...";

    try {
        await apiFetch(`/concepts/${currentLesson.id}/verify`, { method: "PATCH" });
        currentLesson.verificationStatus = "VERIFIED";
        renderVerificationState("VERIFIED");
        showToast("검증을 마쳤습니다.");
    } catch (err) {
        showToast(err.message);
    } finally {
        btn.disabled = false;
        btn.textContent = "검증 완료";
    }
}

function updateQuizScoreLabel(total) {
    const label = document.getElementById("quiz-score-label");
    if (!total) {
        label.textContent = "";
        return;
    }
    const knownCount = Object.values(quizSelfCheck).filter(v => v === "known").length;
    label.textContent = `${knownCount}/${total} 맞힘`;
}

function renderQuizzes(quizzes) {
    const container = document.getElementById("quiz-list");
    if (quizzes.length === 0) {
        container.innerHTML = `<p class="muted">등록된 퀴즈가 없습니다.</p>`;
        updateQuizScoreLabel(0);
        return;
    }

    updateQuizScoreLabel(quizzes.length);

    container.innerHTML = quizzes.map((q, idx) => `
        <div class="quiz-item" id="quiz-item-${idx}">
            <p class="quiz-q">Q${idx + 1}. ${q.question}</p>
            <button type="button" class="btn btn-secondary btn-sm btn-toggle-quiz" data-idx="${idx}">
                정답 보기
            </button>
            <div class="quiz-a hidden" id="quiz-answer-${idx}">
                <p><strong>정답:</strong> ${q.answer}</p>
                ${q.explanation ? `<p class="muted" style="margin-top:4px;">${q.explanation}</p>` : ""}
                <div class="quiz-grade-row">
                    <button type="button" class="btn btn-success-soft btn-sm btn-grade" data-idx="${idx}" data-result="known">
                        맞혔어요
                    </button>
                    <button type="button" class="btn btn-danger btn-sm btn-grade" data-idx="${idx}" data-result="unsure">
                        헷갈렸어요
                    </button>
                </div>
            </div>
            <div id="quiz-picked-${idx}"></div>
        </div>
    `).join("");

    container.querySelectorAll(".btn-toggle-quiz").forEach(btn => {
        btn.addEventListener("click", () => {
            const box = document.getElementById(`quiz-answer-${btn.dataset.idx}`);
            const isOpening = box.classList.contains("hidden");
            box.classList.toggle("hidden");
            btn.textContent = isOpening ? "정답 닫기" : "정답 보기";
        });
    });

    container.querySelectorAll(".btn-grade").forEach(btn => {
        btn.addEventListener("click", () => {
            const idx = Number(btn.dataset.idx);
            const result = btn.dataset.result;
            quizSelfCheck[idx] = result;

            const cardEl = document.getElementById(`quiz-item-${idx}`);
            cardEl.classList.remove("is-known", "is-unsure");
            cardEl.classList.add(result === "known" ? "is-known" : "is-unsure");

            const pickedEl = document.getElementById(`quiz-picked-${idx}`);
            pickedEl.innerHTML = result === "known"
                ? `<span class="quiz-picked-tag known">맞힘</span>`
                : `<span class="quiz-picked-tag unsure">헷갈림</span>`;
            updateQuizScoreLabel(quizzes.length);
        });
    });
}

function renderStep() {
    const steps = currentLesson.steps;
    const step = steps[currentStepIdx];
    const total = steps.length;

    document.getElementById("step-progress-bar").style.width = `${((currentStepIdx + 1) / total) * 100}%`;
    document.getElementById("step-counter").textContent = `${currentStepIdx + 1}/${total}`;
    document.getElementById("step-num-label").textContent = `STEP ${String(currentStepIdx + 1).padStart(2, "0")}`;
    document.getElementById("step-type-badge").textContent = step.stepType;
    document.getElementById("step-title").textContent = step.title;
    document.getElementById("step-content").textContent = step.contentMarkdown;

    const codeWrap = document.getElementById("step-code-wrap");
    if (step.codeSnippet && step.codeSnippet.trim() !== "") {
        codeWrap.classList.remove("hidden");
        document.getElementById("step-code").textContent = step.codeSnippet;
    } else {
        codeWrap.classList.add("hidden");
    }

    document.getElementById("btn-prev-step").disabled = currentStepIdx === 0;
    document.getElementById("btn-next-step").disabled = currentStepIdx === total - 1;

    const quizBox = document.getElementById("quiz-complete-box");
    quizBox.classList.toggle("hidden", currentStepIdx !== total - 1);
}

async function moveStep(delta) {
    const nextIdx = currentStepIdx + delta;
    if (nextIdx < 0 || nextIdx >= currentLesson.steps.length) return;

    currentStepIdx = nextIdx;
    renderStep();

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
    showToast(`완료! 다음 복습일: ${res.nextReviewDate}`);
    await goHome();
}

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
    const countEl = document.getElementById("review-remain-count");

    if (list.length === 0) {
        countEl.classList.add("hidden");
        container.innerHTML = `
            <div class="empty-review-box">
                <strong>오늘 복습할 항목이 없어요</strong>
                <p class="muted">예정일이 되면 여기에 표시됩니다.</p>
            </div>
        `;
        return;
    }

    countEl.textContent = `${list.length}개`;
    countEl.classList.remove("hidden");

    const stageLabels = ["1일차", "3일차", "7일차", "14일차", "30일차"];
    const nextIntervalLabels = ["3일 뒤", "7일 뒤", "14일 뒤", "30일 뒤", "30일 뒤"];

    container.innerHTML = list.map(item => {
        const stageIdx = Math.min(Math.max((item.reviewStage || 1) - 1, 0), stageLabels.length - 1);
        const stageLabel = stageLabels[stageIdx];
        const nextLabel = nextIntervalLabels[stageIdx];
        const keyPoint = item.conceptSummary || item.summary || "";

        return `
            <div class="flash-review-card">
                <div class="flash-card-meta">
                    <span class="flash-stage-pill">${stageLabel} 복습</span>
                    <button type="button" class="btn-link-subtle" onclick="openLesson(${item.conceptId})">
                        레슨 보기 →
                    </button>
                </div>

                <h3 class="flash-card-title">${item.conceptTitle}</h3>

                ${keyPoint ? `
                    <p class="flash-key-point">${keyPoint}</p>
                ` : ""}

                <div class="flash-decision-row">
                    <button type="button" class="btn-decision is-again" onclick="submitReview(${item.conceptId}, false)">
                        <span>헷갈려요</span>
                        <small>내일 다시</small>
                    </button>
                    <button type="button" class="btn-decision is-good" onclick="submitReview(${item.conceptId}, true)">
                        <span>기억나요</span>
                        <small>${nextLabel}</small>
                    </button>
                </div>
            </div>
        `;
    }).join("");
}

window.submitReview = async function(conceptId, correct) {
    const res = await apiFetch(`/studies/${conceptId}/review?userId=${USER_ID}`, {
        method: "POST",
        body: JSON.stringify({ correct })
    });
    showToast(`복습 완료 · 다음 복습일: ${res.nextReviewDate}`);
    await Promise.all([openReviewView(), loadReviewCount()]);
};

init();

if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
        navigator.serviceWorker.register("./sw.js")
            .then(() => console.log("Stackly Service Worker 등록 완료"))
            .catch((err) => console.warn("Service Worker 등록 실패:", err));
    });
}