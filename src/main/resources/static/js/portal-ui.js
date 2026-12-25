(() => {
  const THEME_STORAGE_KEY = "ayurcare_portal_theme";

  function getSystemPreferredTheme() {
    if (window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches) {
      return "dark";
    }
    return "light";
  }

  function getCurrentTheme() {
    const attr = document.documentElement.getAttribute("data-portal-theme");
    if (attr === "dark" || attr === "light") {
      return attr;
    }
    try {
      const saved = localStorage.getItem(THEME_STORAGE_KEY);
      if (saved === "dark" || saved === "light") {
        return saved;
      }
    } catch {
      // Ignore storage access errors
    }
    return getSystemPreferredTheme();
  }

  function applyTheme(theme, { persist = true } = {}) {
    const normalized = theme === "dark" ? "dark" : "light";
    document.documentElement.setAttribute("data-portal-theme", normalized);
    if (persist) {
      try {
        localStorage.setItem(THEME_STORAGE_KEY, normalized);
      } catch {
        // Ignore storage access errors
      }
    }
    updateThemeToggleButton(normalized);
    return normalized;
  }

  function updateThemeToggleButton(theme) {
    const btn = document.getElementById("theme-toggle-btn");
    if (!btn) return;
    const isDark = theme === "dark";
    btn.setAttribute("aria-pressed", String(isDark));
    btn.setAttribute("aria-label", isDark ? "Switch to light mode" : "Switch to dark mode");
    const labelEl = btn.querySelector("[data-theme-label]");
    const sunIcon = btn.querySelector("[data-theme-icon='sun']");
    const moonIcon = btn.querySelector("[data-theme-icon='moon']");
    if (labelEl) {
      labelEl.textContent = isDark ? "Light" : "Dark";
    }
    if (sunIcon) sunIcon.hidden = !isDark;
    if (moonIcon) moonIcon.hidden = isDark;
  }

  function initTheme() {
    const current = getCurrentTheme();
    applyTheme(current, { persist: false });

    const btn = document.getElementById("theme-toggle-btn");
    if (btn && !btn.dataset.themeBound) {
      btn.dataset.themeBound = "1";
      btn.addEventListener("click", () => {
        const next = getCurrentTheme() === "dark" ? "light" : "dark";
        applyTheme(next, { persist: true });
      });
    }
  }

  function initMobileNav() {
    const toggleBtn = document.getElementById("mobile-nav-toggle");
    const sidebar = document.querySelector(".workspace-sidebar");
    const backdrop = document.getElementById("sidebar-backdrop");
    if (!toggleBtn || !sidebar) return;
    if (toggleBtn.dataset.navBound) return;
    toggleBtn.dataset.navBound = "1";

    function setDrawerOpen(open) {
      sidebar.classList.toggle("is-open", open);
      if (backdrop) {
        backdrop.hidden = !open;
      }
      toggleBtn.setAttribute("aria-expanded", String(open));
      document.body.classList.toggle("portal-drawer-open", open);
    }

    toggleBtn.addEventListener("click", () => {
      const isOpen = sidebar.classList.contains("is-open");
      setDrawerOpen(!isOpen);
    });

    if (backdrop) {
      backdrop.addEventListener("click", () => setDrawerOpen(false));
    }

    sidebar.addEventListener("click", (event) => {
      const navBtn = event.target.closest(".sidebar-nav-btn");
      if (navBtn && window.innerWidth <= 1024) {
        setDrawerOpen(false);
      }
    });

    document.addEventListener("keydown", (event) => {
      if (event.key === "Escape" && sidebar.classList.contains("is-open")) {
        setDrawerOpen(false);
        toggleBtn.focus();
      }
    });
  }

  function ensureToastStack() {
    let stack = document.getElementById("portal-toast-stack");
    if (!stack) {
      stack = document.createElement("div");
      stack.id = "portal-toast-stack";
      stack.className = "toast-stack";
      stack.setAttribute("aria-live", "polite");
      stack.setAttribute("aria-atomic", "false");
      document.body.appendChild(stack);
    }
    return stack;
  }

  function showToast(message, type = "info", durationMs = 4500) {
    if (!message) return;
    const stack = ensureToastStack();
    const toast = document.createElement("div");
    const variant = ["success", "error", "warning", "info"].includes(type) ? type : "info";
    toast.className = `toast toast-${variant}`;
    toast.setAttribute("role", variant === "error" ? "alert" : "status");

    const text = document.createElement("span");
    text.className = "toast-message";
    text.textContent = String(message);

    const closeBtn = document.createElement("button");
    closeBtn.type = "button";
    closeBtn.className = "toast-close";
    closeBtn.setAttribute("aria-label", "Dismiss notification");
    closeBtn.textContent = "×";
    closeBtn.addEventListener("click", () => toast.remove());

    toast.append(text, closeBtn);
    stack.appendChild(toast);

    if (durationMs > 0) {
      window.setTimeout(() => {
        if (toast.isConnected) {
          toast.remove();
        }
      }, durationMs);
    }
  }

  function setConnectionStatus(state, label) {
    const pill = document.getElementById("portal-connection-pill");
    if (!pill) return;
    if (!state) {
      pill.hidden = true;
      return;
    }
    pill.hidden = false;
    pill.className = `conn-pill conn-${state}`;
    const textEl = pill.querySelector("[data-conn-label]");
    if (textEl) {
      textEl.textContent = label || state;
    }
  }

  function renderLoading(el, message = "Loading...") {
    if (!el) return;
    const safeMsg = window.ClinicApi ? window.ClinicApi.escapeHtml(message) : String(message);
    el.className = "state-box state-loading";
    el.innerHTML = `<div class="spinner" aria-hidden="true"></div><p>${safeMsg}</p>`;
    el.hidden = false;
  }

  function renderEmpty(el, title = "No records found", subtitle = "") {
    if (!el) return;
    const esc = window.ClinicApi ? window.ClinicApi.escapeHtml : (v) => String(v || "");
    el.className = "state-box state-empty";
    el.innerHTML = `<p class="state-title">${esc(title)}</p>${
      subtitle ? `<p class="state-subtitle">${esc(subtitle)}</p>` : ""
    }`;
    el.hidden = false;
  }

  function renderError(el, message = "Something went wrong.") {
    if (!el) return;
    const esc = window.ClinicApi ? window.ClinicApi.escapeHtml : (v) => String(v || "");
    el.className = "state-box state-error";
    el.innerHTML = `<p class="state-title">${esc(message)}</p>`;
    el.hidden = false;
  }

  function setButtonLoading(btn, loading, loadingText) {
    if (!btn) return;
    if (loading) {
      if (!btn.dataset.originalText) {
        btn.dataset.originalText = btn.textContent;
      }
      btn.disabled = true;
      if (loadingText) btn.textContent = loadingText;
    } else {
      btn.disabled = false;
      if (btn.dataset.originalText) {
        btn.textContent = btn.dataset.originalText;
        delete btn.dataset.originalText;
      }
    }
  }

  document.addEventListener("DOMContentLoaded", () => {
    initTheme();
    initMobileNav();
  });

  window.ClinicPortalUI = {
    getCurrentTheme,
    applyTheme,
    initTheme,
    initMobileNav,
    showToast,
    setConnectionStatus,
    renderLoading,
    renderEmpty,
    renderError,
    setButtonLoading,
  };
})();
