document.getElementById("registerForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;
    const fullName = document.getElementById("fullName") ? document.getElementById("fullName").value.trim() : "";
    const err = document.getElementById("errorBox");
    err.classList.add("hidden");
    const body = { email, password };
    if (fullName) {
        body.fullName = fullName;
    }
    const { ok, data } = await apiPostJson("/api/auth/register", body, false);
    if (!ok) {
        err.textContent = data.error || "Registration failed";
        err.classList.remove("hidden");
        return;
    }
    setSession(data.email, data.access_token, data.user_id);
    window.location.href = "/app.html";
});
