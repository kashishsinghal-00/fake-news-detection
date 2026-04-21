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

const historyList = document.getElementById("historyList");
const errorBox = document.getElementById("errorBox");
const loadMoreBtn = document.getElementById("loadMoreBtn");

let page = 0;
let totalPages = 1;
const pageSize = 15;

async function loadPage(nextPage) {
    hideError();
    const { ok, data, status } = await apiGetJson(
        `/api/history?page=${nextPage}&size=${pageSize}`,
        true
    );
    if (status === 401) {
        clearSession();
        window.location.href = "/login.html";
        return;
    }
    if (!ok) {
        showError(data.error || data.message || "Could not load history.");
        return;
    }
    page = data.page;
    totalPages = data.total_pages;
    const items = data.content || [];
    if (nextPage === 0) {
        historyList.innerHTML = "";
    }
    if (!items.length && nextPage === 0) {
        historyList.innerHTML = "<p class='muted'>No checks saved yet. Use the checker to analyze news.</p>";
    }
    for (const row of items) {
        historyList.appendChild(renderRow(row));
    }
    loadMoreBtn.classList.toggle("hidden", page >= totalPages - 1 || totalPages <= 1);
}

function renderRow(row) {
    const div = document.createElement("div");
    div.className = "source-item";
    const created = row.created_at ? new Date(row.created_at).toLocaleString() : "";
    const prob =
        row.probability_real != null ? ` · P(real) ${Math.round(row.probability_real)}%` : "";
    const claimed = row.claimed_source_url
        ? `<p class="muted" style="margin:0.35rem 0 0;font-size:0.85rem">Source: ${escapeHtml(row.claimed_source_url)}</p>`
        : "";
    div.innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:0.5rem;flex-wrap:wrap">
            <strong>${escapeHtml(row.verdict || "")}</strong>
            <span class="muted" style="font-size:0.85rem">${escapeHtml(created)}</span>
        </div>
        <p class="muted" style="margin:0.35rem 0 0">Confidence ${row.confidence ?? 0}%${prob}</p>
        ${claimed}
        <p style="margin:0.5rem 0 0;line-height:1.45">${escapeHtml(truncate(row.news_text || "", 420))}</p>
    `;
    return div;
}

function truncate(s, max) {
    if (!s || s.length <= max) {
        return s;
    }
    return s.slice(0, max) + "…";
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

loadMoreBtn.addEventListener("click", () => {
    loadPage(page + 1);
});

loadPage(0);
