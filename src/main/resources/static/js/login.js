document.getElementById("loginForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;
    const err = document.getElementById("errorBox");
    err.classList.add("hidden");
    const { ok, data } = await apiPostJson("/api/auth/login", { email, password }, false);
    if (!ok) {
        err.textContent = data.error || data.message || "Login failed";
        err.classList.remove("hidden");
        return;
    }
    setSession(data.email, data.access_token, data.user_id);
    window.location.href = "/app.html";
});
