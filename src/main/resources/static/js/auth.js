const TOKEN_KEY = "fakenews_token";
const EMAIL_KEY = "fakenews_email";
const USER_ID_KEY = "fakenews_user_id";

function getToken() {
    return localStorage.getItem(TOKEN_KEY);
}

function setSession(email, token, userId) {
    localStorage.setItem(EMAIL_KEY, email);
    localStorage.setItem(TOKEN_KEY, token);
    if (userId != null && userId !== undefined) {
        localStorage.setItem(USER_ID_KEY, String(userId));
    }
}

function clearSession() {
    localStorage.removeItem(EMAIL_KEY);
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_ID_KEY);
}

function requireAuth() {
    if (!getToken()) {
        window.location.href = "/login.html";
    }
}

async function apiPostJson(path, body, auth) {
    const headers = { "Content-Type": "application/json" };
    if (auth && getToken()) {
        headers["Authorization"] = "Bearer " + getToken();
    }
    const res = await fetch(path, {
        method: "POST",
        headers,
        body: JSON.stringify(body),
    });
    const data = await res.json().catch(() => ({}));
    return { ok: res.ok, status: res.status, data };
}

async function apiGetJson(path, auth) {
    const headers = {};
    if (auth && getToken()) {
        headers["Authorization"] = "Bearer " + getToken();
    }
    const res = await fetch(path, { headers });
    const data = await res.json().catch(() => ({}));
    return { ok: res.ok, status: res.status, data };
}
