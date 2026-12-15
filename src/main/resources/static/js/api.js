function getCookie(name) {
  const prefix = name + "=";
  const parts = document.cookie.split(";");
  for (let part of parts) {
    part = part.trim();
    if (part.startsWith(prefix)) {
      return decodeURIComponent(part.substring(prefix.length));
    }
  }
  return null;
}

async function apiFetch(url, options = {}) {
  const method = (options.method || "GET").toUpperCase();
  const headers = new Headers(options.headers || {});

  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const xsrf = getCookie("XSRF-TOKEN");
    if (xsrf) {
      headers.set("X-XSRF-TOKEN", xsrf);
    }
  }

  const response = await fetch(url, {
    ...options,
    headers,
    credentials: "same-origin"
  });

  if (response.status === 401 && !window.location.pathname.endsWith("/login.html")) {
    window.location.href = "/login.html";
    throw new Error("Authentication required");
  }

  return response;
}

async function ensureSession(activeNav) {
  const res = await apiFetch("/api/auth/me");
  if (!res.ok) {
    window.location.href = "/login.html";
    return null;
  }
  const user = await res.json();
  renderTopbar(user, activeNav);
  return user;
}

function renderTopbar(user, activeNav) {
  const container = document.getElementById("topbar-mount");
  if (!container) return;

  const isAdmin = user.role === "ADMIN";
  container.innerHTML = `
    <header class="topbar">
      <a class="brand" href="/index.html">
        <span>Digital Evidence Management</span>
        <span class="brand-badge">SHA-256</span>
      </a>
      <nav class="nav-links">
        <a href="/index.html" class="${activeNav === "dashboard" ? "active" : ""}">Evidence Vault</a>
        <a href="/upload.html" class="${activeNav === "upload" ? "active" : ""}">Upload Evidence</a>
        ${isAdmin ? `<a href="/audit.html" class="${activeNav === "audit" ? "active" : ""}">Audit &amp; Users</a>` : ""}
      </nav>
      <div class="user-bar">
        <span>${escapeHtml(user.fullName)} (${escapeHtml(user.role)})</span>
        <button id="logout-btn" class="btn btn-secondary btn-sm" type="button">Logout</button>
      </div>
    </header>
  `;

  document.getElementById("logout-btn").addEventListener("click", async () => {
    await apiFetch("/api/auth/logout", { method: "POST" });
    window.location.href = "/login.html";
  });
}

function escapeHtml(value) {
  if (value === null || value === undefined) return "";
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function formatDate(iso) {
  if (!iso) return "-";
  return new Date(iso).toLocaleString();
}

function formatBytes(bytes) {
  if (bytes === 0) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(1024));
  return (bytes / Math.pow(1024, i)).toFixed(i === 0 ? 0 : 1) + " " + units[i];
}

function integrityBadge(intact) {
  if (intact === true) return '<span class="badge badge-intact">INTACT</span>';
  if (intact === false) return '<span class="badge badge-tampered">TAMPERED</span>';
  return '<span class="badge badge-neutral">UNVERIFIED</span>';
}
