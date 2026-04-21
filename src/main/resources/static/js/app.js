requireAuth();

const userEmail = document.getElementById("userEmail");
if (userEmail) {
    userEmail.textContent = localStorage.getItem("fakenews_email") || "";
}

document.getElementById("logoutBtn").addEventListener("click", (e) => {
    e.preventDefault();
    clearSession();
    window.location.href = "/login.html";
});

const checkBtn = document.getElementById("checkBtn");
const newsText = document.getElementById("newsText");
const providedSourcesEl = document.getElementById("providedSources");
const resultCard = document.getElementById("resultCard");
const verdictText = document.getElementById("verdictText");
const probText = document.getElementById("probText");
const statusText = document.getElementById("statusText");
const confidenceText = document.getElementById("confidenceText");
const countsText = document.getElementById("countsText");
const dateNote = document.getElementById("dateNote");
const claimedNote = document.getElementById("claimedNote");
const detailNote = document.getElementById("detailNote");
const sourcesList = document.getElementById("sourcesList");
const errorBox = document.getElementById("errorBox");

checkBtn.addEventListener("click", async () => {
    const text = newsText.value.trim();
    if (!text) {
        showError("Please enter some news text.");
        return;
    }

    hideError();
    checkBtn.disabled = true;
    checkBtn.textContent = "Checking...";

    try {
        const body = {
            newsText: text,
        };
        const extraSrc = providedSourcesEl
            ? providedSourcesEl.value
                  .split(/\r?\n/)
                  .map((s) => s.trim())
                  .filter(Boolean)
            : [];
        if (extraSrc.length) {
            body.provided_sources = extraSrc;
        }

        const { ok, data, status } = await apiPostJson("/api/check-news", body, true);
        if (status === 401) {
            clearSession();
            window.location.href = "/login.html";
            return;
        }
        if (!ok) {
            showError(data.error || "Failed to check news.");
            resultCard.classList.add("hidden");
            return;
        }

        hideError();
        renderResult(data);
    } catch {
        showError("Unable to connect to backend. Please try again.");
        resultCard.classList.add("hidden");
    } finally {
        checkBtn.disabled = false;
        checkBtn.textContent = "Check news";
    }
});

const VERDICT_LABELS = {
    en: {
        ABSOLUTE_TRUE: "Absolute — likely true",
        PROBABLE_TRUE: "Probable — true",
        PROBABLE_FAKE: "Probable — fake / misleading",
        ABSOLUTE_FAKE: "Absolute — likely fake",
    },
    hi: {
        ABSOLUTE_TRUE: "निश्चित — सच की ओर",
        PROBABLE_TRUE: "संभावित — सच",
        PROBABLE_FAKE: "संभावित — झूठ / भ्रामक",
        ABSOLUTE_FAKE: "निश्चित — झूठ की ओर",
    },
};

function verdictLangKey(lang) {
    return lang === "hi" ? "hi" : "en";
}

function renderResult(data) {
    resultCard.classList.remove("hidden");
    const resolved = data.resolved_language || "en";
    const vk = verdictLangKey(resolved);
    const labels = VERDICT_LABELS[vk];
    const v = data.verdict || "";
    verdictText.textContent = data.status || "—";

    const pr = data.probability_real;
    probText.textContent =
        typeof pr === "number" ? `${Math.round(pr)}% real (model estimate)` : "—";

    const tech = labels[v] || v || "—";
    const confFl = data.conflict_detected ? " · conflict flagged" : "";
    const mx = typeof data.max_cosine_similarity === "number" ? data.max_cosine_similarity : null;
    statusText.textContent =
        mx != null ? `${tech}${confFl} · max cosine ${mx.toFixed(3)}` : `${tech}${confFl}`;
    confidenceText.textContent = `${data.confidence ?? 0}%`;

    const tc = data.trusted_source_count ?? 0;
    const uc = data.unknown_source_count ?? 0;
    const lc = data.low_trust_source_count ?? 0;
    countsText.textContent = `Top matches — trusted: ${tc}, unknown: ${uc}, low-trust: ${lc}`;

    const ed = data.extracted_date;
    let dn = data.date_analysis_note || "";
    if (data.date_event_note) {
        dn = (dn ? dn + " " : "") + data.date_event_note;
    }
    dateNote.textContent = dn || "—";
    dateNote.classList.remove("hidden");

    let cn = data.claimed_source_analysis || "";
    if (data.provided_sources_summary) {
        cn = cn ? `${cn} ${data.provided_sources_summary}` : data.provided_sources_summary;
    }
    if (cn) {
        claimedNote.textContent = cn;
        claimedNote.classList.remove("hidden");
    } else {
        claimedNote.textContent = "";
        claimedNote.classList.add("hidden");
    }

    if (detailNote) {
        const d = data.detail || "";
        if (d) {
            detailNote.textContent = d;
            detailNote.classList.remove("hidden");
        } else {
            detailNote.textContent = "";
            detailNote.classList.add("hidden");
        }
    }

    sourcesList.innerHTML = "";

    const sources = data.matched_sources || [];
    if (!sources.length) {
        sourcesList.innerHTML = "<p class='muted'>No matching sources found.</p>";
        return;
    }

    for (const src of sources) {
        const item = document.createElement("div");
        item.className = "source-item";
        const cred = src.source_credibility || "UNKNOWN";
        const badgeClass =
            cred === "TRUSTED" ? "badge-trusted" : cred === "LOW_TRUST" ? "badge-low" : "badge-unknown";
        item.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:0.5rem;flex-wrap:wrap">
                <h4>${escapeHtml(src.title || "Untitled source")}</h4>
                <span class="badge ${badgeClass}">${escapeHtml(cred)}</span>
            </div>
            <p class="muted" style="margin:0.25rem 0 0;font-size:0.85rem">${escapeHtml(src.outlet_domain || "")}</p>
            <a href="${escapeAttr(src.url || "#")}" target="_blank" rel="noopener noreferrer">${escapeHtml(src.url || "")}</a>
            <p class="score">Blend score: ${src.similarity_score ?? 0}% · TF‑IDF cosine: ${(src.cosine_tfidf ?? 0).toFixed(3)} · Tier: ${escapeHtml(src.credibility_tier || "")} (${src.credibility_score ?? ""})</p>
        `;
        sourcesList.appendChild(item);
    }
}

function showError(message) {
    errorBox.textContent = message;
    errorBox.classList.remove("hidden");
}

function hideError() {
    errorBox.classList.add("hidden");
    errorBox.textContent = "";
}

function escapeHtml(text) {
    return String(text)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#039;");
}

function escapeAttr(text) {
    return escapeHtml(text);
}
