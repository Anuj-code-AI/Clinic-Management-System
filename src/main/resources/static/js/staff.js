(() => {
  const api = window.ClinicApi;
  const auth = window.ClinicAuth;

  const EXPECTED_ROLE = "STAFF";
  const POLL_INTERVAL_MS = 15000;

  const authLoading = document.getElementById("auth-loading");
  const authGate = document.getElementById("auth-gate");
  const dashboard = document.getElementById("portal-dashboard");

  const navUserPill = document.getElementById("nav-user-pill");
  const navUserAvatar = document.getElementById("nav-user-avatar");
  const navUserName = document.getElementById("nav-user-name");
  const navUserRole = document.getElementById("nav-user-role");
  const logoutBtn = document.getElementById("logout-btn");

  const loginForm = document.getElementById("login-form");
  const loginUsername = document.getElementById("login-username");
  const loginPassword = document.getElementById("login-password");
  const loginSubmitBtn = document.getElementById("login-submit-btn");
  const loginError = document.getElementById("login-error");
  const dashboardAlert = document.getElementById("dashboard-alert");

  // Tabs
  const tabBtns = Array.from(document.querySelectorAll(".sidebar-nav-btn[data-tab]"));
  const tabPanels = {
    queue: document.getElementById("tab-queue"),
    walkin: document.getElementById("tab-walkin"),
    patients: document.getElementById("tab-patients"),
  };

  // KPIs
  const kpiReserved = document.getElementById("staff-kpi-reserved");
  const kpiWaiting = document.getElementById("staff-kpi-waiting");
  const kpiInConsult = document.getElementById("staff-kpi-in-consult");
  const kpiLastToken = document.getElementById("staff-kpi-last-token");
  const queueGotoWalkinBtn = document.getElementById("queue-goto-walkin-btn");

  // Queue elements
  const queueDateInput = document.getElementById("queue-date");
  const queueStatusFilter = document.getElementById("queue-status-filter");
  const queueSourceFilter = document.getElementById("queue-source-filter");
  const queueSearchInput = document.getElementById("queue-search");
  const queueRefreshBtn = document.getElementById("queue-refresh-btn");
  const queueLastUpdated = document.getElementById("queue-last-updated");
  const queueState = document.getElementById("queue-state");
  const queueTableWrap = document.getElementById("queue-table-wrap");
  const queueTbody = document.getElementById("queue-tbody");

  // Cancel modal
  const cancelModal = document.getElementById("cancel-modal");
  const cancelReasonInput = document.getElementById("cancel-reason-input");
  const cancelModalError = document.getElementById("cancel-modal-error");
  const cancelModalClose = document.getElementById("cancel-modal-close");
  const cancelModalConfirm = document.getElementById("cancel-modal-confirm");

  // Walk-in elements
  const walkinModeExisting = document.getElementById("walkin-mode-existing");
  const walkinModeNew = document.getElementById("walkin-mode-new");
  const walkinExistingPane = document.getElementById("walkin-existing-pane");
  const walkinNewForm = document.getElementById("walkin-new-form");
  const walkinError = document.getElementById("walkin-error");
  const walkinPatientSearch = document.getElementById("walkin-patient-search");
  const walkinSearchBtn = document.getElementById("walkin-search-btn");
  const walkinSearchResults = document.getElementById("walkin-search-results");
  const walkinNewSubmit = document.getElementById("walkin-new-submit");
  const walkinResultEmpty = document.getElementById("walkin-result-empty");
  const walkinResultCard = document.getElementById("walkin-result-card");

  // Patients & Consents elements
  const patientNewToggle = document.getElementById("patient-new-toggle");
  const patientCreateForm = document.getElementById("patient-create-form");
  const patientCreateError = document.getElementById("patient-create-error");
  const pcCancelBtn = document.getElementById("pc-cancel-btn");
  const pcSubmitBtn = document.getElementById("pc-submit-btn");
  const patientSearchInput = document.getElementById("patient-search-input");
  const patientSearchBtn = document.getElementById("patient-search-btn");
  const patientsState = document.getElementById("patients-state");
  const patientsTableWrap = document.getElementById("patients-table-wrap");
  const patientsTbody = document.getElementById("patients-tbody");
  const patientDetailEmpty = document.getElementById("patient-detail-empty");
  const patientDetailPane = document.getElementById("patient-detail-pane");
  const patientDetailError = document.getElementById("patient-detail-error");
  const patientUpdateForm = document.getElementById("patient-update-form");
  const pdSaveBtn = document.getElementById("pd-save-btn");
  const consentCurrentList = document.getElementById("consent-current-list");
  const consentHistoryList = document.getElementById("consent-history-list");

  const CONSENT_TYPES = [
    { key: "WHATSAPP_PRESCRIPTION_DELIVERY", label: "WhatsApp Prescription Delivery" },
    { key: "DATA_PROCESSING", label: "Data Processing" },
    { key: "TESTIMONIAL_PUBLICATION", label: "Testimonial Publication" },
  ];

  let pollTimer = null;
  let activeTab = "queue";
  let pendingCancelId = null;
  let selectedPatientId = null;

  function showAlert(el, message, type = "error") {
    if (!message) {
      el.hidden = true;
      el.textContent = "";
      return;
    }
    el.className = `alert alert-${type}`;
    el.textContent = message;
    el.hidden = false;
  }

  function statusPillClass(status) {
    const s = String(status || "").toLowerCase();
    if (s === "waiting" || s === "reserved") return "status-waiting";
    if (s === "in_consultation") return "status-in-progress";
    if (s === "completed") return "status-completed";
    if (s === "cancelled" || s === "expired") return "status-cancelled";
    if (s === "skipped") return "status-skipped";
    return "status-neutral";
  }

  function showLoginGate(message = "") {
    stopPolling();
    dashboard.hidden = true;
    authLoading.hidden = true;
    navUserPill.hidden = true;
    authGate.hidden = false;
    showAlert(loginError, message, "error");
  }

  function showDashboard(user) {
    authLoading.hidden = true;
    authGate.hidden = true;
    dashboard.hidden = false;
    navUserPill.hidden = false;
    const name = user.username || "Staff";
    navUserAvatar.textContent = name.charAt(0).toUpperCase();
    navUserName.textContent = name;
    navUserRole.textContent = user.role;

    queueDateInput.value = api.getTodayIST();
    loadQueue();
    loadPatients();
    startPolling();
  }

  function startPolling() {
    stopPolling();
    pollTimer = setInterval(() => {
      if (!document.hidden && activeTab === "queue" && !dashboard.hidden) {
        loadQueue({ silent: true });
      }
    }, POLL_INTERVAL_MS);
  }

  function stopPolling() {
    if (pollTimer) {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  }

  // Tab switching
  function switchTab(tabName) {
    activeTab = tabName;
    tabBtns.forEach((b) => b.classList.toggle("active", b.dataset.tab === tabName));
    Object.entries(tabPanels).forEach(([key, panel]) => {
      panel.hidden = key !== tabName;
    });
    if (tabName === "queue") loadQueue();
    if (tabName === "patients") loadPatients();
  }

  tabBtns.forEach((btn) => {
    btn.addEventListener("click", () => switchTab(btn.dataset.tab));
  });

  if (queueGotoWalkinBtn) {
    queueGotoWalkinBtn.addEventListener("click", () => switchTab("walkin"));
  }

  document.addEventListener("visibilitychange", () => {
    if (!document.hidden && activeTab === "queue" && !dashboard.hidden) {
      loadQueue({ silent: true });
    }
  });

  // Queue loading
  async function loadQueueCounter(dateStr) {
    if (!kpiLastToken) return;
    if (!dateStr) {
      kpiLastToken.textContent = "—";
      return;
    }
    try {
      const counter = await api.get(`/api/v1/queue-counters/${encodeURIComponent(dateStr)}`);
      kpiLastToken.textContent = counter?.lastAllocatedNumber != null ? `#${counter.lastAllocatedNumber}` : "0";
    } catch {
      kpiLastToken.textContent = "—";
    }
  }

  async function loadQueue({ silent = false } = {}) {
    if (!silent) {
      queueState.textContent = "Loading queue...";
      queueState.hidden = false;
      queueTableWrap.hidden = true;
    }

    const selectedDate = queueDateInput.value || api.getTodayIST();
    const params = new URLSearchParams({
      page: "0",
      size: "50",
      sort: "queueNumber,asc",
    });
    if (selectedDate) params.set("date", selectedDate);
    if (queueStatusFilter.value) params.set("status", queueStatusFilter.value);
    if (queueSourceFilter.value) params.set("source", queueSourceFilter.value);
    if (queueSearchInput.value.trim()) params.set("search", queueSearchInput.value.trim());

    loadQueueCounter(selectedDate);

    try {
      const pageData = await api.get(`/api/v1/queue?${params.toString()}`);
      const items = Array.isArray(pageData?.content) ? pageData.content : [];
      queueLastUpdated.textContent = `Updated ${api.formatDateTimeIST(new Date().toISOString())}`;

      if (kpiReserved) kpiReserved.textContent = String(items.filter((e) => e.status === "RESERVED").length);
      if (kpiWaiting) kpiWaiting.textContent = String(items.filter((e) => e.status === "WAITING").length);
      if (kpiInConsult) kpiInConsult.textContent = String(items.filter((e) => e.status === "IN_CONSULTATION").length);

      if (items.length === 0) {
        queueState.textContent = "No queue entries match the current filters.";
        queueState.hidden = false;
        queueTableWrap.hidden = true;
        return;
      }

      queueTbody.innerHTML = items
        .map((entry) => {
          const canCheckIn = entry.status === "RESERVED";
          const canSkip = entry.status === "RESERVED" || entry.status === "WAITING";
          const canCancel = entry.status === "RESERVED" || entry.status === "WAITING" || entry.status === "SKIPPED";

          return `
            <tr>
              <td><strong>#${api.escapeHtml(entry.queueNumber)}</strong></td>
              <td>${api.escapeHtml(entry.patientName)}</td>
              <td class="mono">${api.escapeHtml(entry.patientPhone)}</td>
              <td>${api.escapeHtml(entry.source)}</td>
              <td><span class="status-pill ${statusPillClass(entry.status)}">${api.escapeHtml(entry.status)}</span></td>
              <td>${api.escapeHtml(api.formatDateTimeIST(entry.checkedInAt))}</td>
              <td>
                <div class="table-actions">
                  ${canCheckIn ? `<button type="button" class="btn btn-primary btn-xs" data-action="check-in" data-id="${api.escapeHtml(entry.id)}">Check In</button>` : ""}
                  ${canSkip ? `<button type="button" class="btn btn-secondary btn-xs" data-action="skip" data-id="${api.escapeHtml(entry.id)}">Skip</button>` : ""}
                  ${canCancel ? `<button type="button" class="btn btn-danger btn-xs" data-action="cancel" data-id="${api.escapeHtml(entry.id)}">Cancel</button>` : ""}
                </div>
              </td>
            </tr>
          `;
        })
        .join("");

      queueState.hidden = true;
      queueTableWrap.hidden = false;
    } catch (err) {
      queueState.textContent = err?.message || "Failed to load queue.";
      queueState.hidden = false;
      queueTableWrap.hidden = true;
    }
  }

  queueTbody.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-action]");
    if (!btn) return;
    const id = btn.dataset.id;
    const action = btn.dataset.action;

    if (action === "cancel") {
      pendingCancelId = id;
      cancelReasonInput.value = "";
      showAlert(cancelModalError, "");
      cancelModal.hidden = false;
      cancelReasonInput.focus();
      return;
    }

    btn.disabled = true;
    try {
      await api.patch(`/api/v1/queue/${encodeURIComponent(id)}/${action}`);
      showAlert(dashboardAlert, `Queue entry ${action === "check-in" ? "checked in" : "skipped"}.`, "success");
      await loadQueue();
    } catch (err) {
      showAlert(dashboardAlert, err?.message || "Action failed.", "error");
      btn.disabled = false;
    }
  });

  cancelModalClose.addEventListener("click", () => {
    cancelModal.hidden = true;
    pendingCancelId = null;
  });

  cancelModalConfirm.addEventListener("click", async () => {
    if (!pendingCancelId) return;
    const reason = cancelReasonInput.value.trim();
    if (!reason) {
      showAlert(cancelModalError, "Cancellation reason is required.");
      return;
    }
    cancelModalConfirm.disabled = true;
    try {
      await api.patch(`/api/v1/queue/${encodeURIComponent(pendingCancelId)}/cancel`, { reason });
      cancelModal.hidden = true;
      pendingCancelId = null;
      showAlert(dashboardAlert, "Queue entry cancelled.", "success");
      await loadQueue();
    } catch (err) {
      showAlert(cancelModalError, err?.message || "Could not cancel queue entry.");
    } finally {
      cancelModalConfirm.disabled = false;
    }
  });

  [queueDateInput, queueStatusFilter, queueSourceFilter].forEach((el) =>
    el.addEventListener("change", () => loadQueue())
  );
  queueSearchInput.addEventListener("input", () => loadQueue());
  queueRefreshBtn.addEventListener("click", () => loadQueue());

  // Walk-in registration
  walkinModeExisting.addEventListener("click", () => {
    walkinModeExisting.className = "btn btn-primary btn-xs";
    walkinModeNew.className = "btn btn-secondary btn-xs";
    walkinExistingPane.hidden = false;
    walkinNewForm.hidden = true;
    showAlert(walkinError, "");
  });

  walkinModeNew.addEventListener("click", () => {
    walkinModeNew.className = "btn btn-primary btn-xs";
    walkinModeExisting.className = "btn btn-secondary btn-xs";
    walkinExistingPane.hidden = true;
    walkinNewForm.hidden = false;
    showAlert(walkinError, "");
  });

  function showWalkInConfirmation(res) {
    walkinResultEmpty.hidden = true;
    walkinResultCard.hidden = false;
    document.getElementById("wi-res-name").textContent = res.patientName || "—";
    document.getElementById("wi-res-number").textContent = res.queueNumber != null ? `#${res.queueNumber}` : "—";
    document.getElementById("wi-res-date").textContent = api.formatDateOnly(res.queueDate);
    document.getElementById("wi-res-status").textContent = res.status || "—";
    document.getElementById("wi-res-source").textContent = res.source || "—";
  }

  async function searchWalkInPatients() {
    const q = walkinPatientSearch.value.trim();
    walkinSearchResults.textContent = "Searching...";
    try {
      const page = await api.get(`/api/v1/patients?search=${encodeURIComponent(q)}&page=0&size=10`);
      const list = Array.isArray(page?.content) ? page.content : [];
      if (list.length === 0) {
        walkinSearchResults.textContent = "No matching patients found.";
        return;
      }
      walkinSearchResults.innerHTML = `
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Name</th><th>Phone</th><th>Action</th></tr></thead>
            <tbody>
              ${list
                .map(
                  (p) => `
                <tr>
                  <td>${api.escapeHtml(p.fullName)}</td>
                  <td class="mono">${api.escapeHtml(p.phone)}</td>
                  <td><button type="button" class="btn btn-primary btn-xs" data-walkin-patient="${api.escapeHtml(p.id)}">Add Walk-In</button></td>
                </tr>`
                )
                .join("")}
            </tbody>
          </table>
        </div>`;
    } catch (err) {
      walkinSearchResults.textContent = err?.message || "Search failed.";
    }
  }

  walkinSearchBtn.addEventListener("click", searchWalkInPatients);

  walkinSearchResults.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-walkin-patient]");
    if (!btn) return;
    btn.disabled = true;
    showAlert(walkinError, "");
    try {
      const res = await api.post("/api/v1/walk-ins", { patientId: btn.dataset.walkinPatient });
      showWalkInConfirmation(res);
      showAlert(dashboardAlert, `Walk-in registered (#${res.queueNumber}).`, "success");
    } catch (err) {
      showAlert(walkinError, err?.message || "Walk-in registration failed.");
    } finally {
      btn.disabled = false;
    }
  });

  walkinNewForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    showAlert(walkinError, "");
    const payload = {
      fullName: document.getElementById("wi-fullName").value.trim(),
      phone: document.getElementById("wi-phone").value.trim(),
      email: document.getElementById("wi-email").value.trim() || null,
      dateOfBirth: document.getElementById("wi-dob").value || null,
      gender: document.getElementById("wi-gender").value || null,
      address: document.getElementById("wi-address").value.trim() || null,
    };

    if (!payload.fullName || !payload.phone) {
      showAlert(walkinError, "Full name and E.164 phone number are required.");
      return;
    }

    walkinNewSubmit.disabled = true;
    try {
      const res = await api.post("/api/v1/walk-ins", payload);
      showWalkInConfirmation(res);
      walkinNewForm.reset();
      showAlert(dashboardAlert, `Walk-in registered (#${res.queueNumber}).`, "success");
    } catch (err) {
      showAlert(walkinError, err?.message || "Walk-in registration failed.");
    } finally {
      walkinNewSubmit.disabled = false;
    }
  });

  // Patients & Consents
  patientNewToggle.addEventListener("click", () => {
    patientCreateForm.hidden = !patientCreateForm.hidden;
    showAlert(patientCreateError, "");
  });
  pcCancelBtn.addEventListener("click", () => {
    patientCreateForm.hidden = true;
    patientCreateForm.reset();
  });

  async function loadPatients() {
    patientsState.textContent = "Loading patients...";
    patientsState.hidden = false;
    patientsTableWrap.hidden = true;

    const q = patientSearchInput.value.trim();
    const params = new URLSearchParams({ page: "0", size: "20" });
    if (q) params.set("search", q);

    try {
      const page = await api.get(`/api/v1/patients?${params.toString()}`);
      const list = Array.isArray(page?.content) ? page.content : [];
      if (list.length === 0) {
        patientsState.textContent = "No patients found.";
        return;
      }
      patientsTbody.innerHTML = list
        .map(
          (p) => `
          <tr>
            <td>${api.escapeHtml(p.fullName)}</td>
            <td class="mono">${api.escapeHtml(p.phone)}</td>
            <td><span class="status-pill ${p.active ? "status-active" : "status-inactive"}">${p.active ? "Active" : "Inactive"}</span></td>
            <td><button type="button" class="btn btn-secondary btn-xs" data-select-patient="${api.escapeHtml(p.id)}">View</button></td>
          </tr>`
        )
        .join("");
      patientsState.hidden = true;
      patientsTableWrap.hidden = false;
    } catch (err) {
      patientsState.textContent = err?.message || "Failed to load patients.";
    }
  }

  patientSearchBtn.addEventListener("click", loadPatients);
  patientSearchInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      loadPatients();
    }
  });

  patientCreateForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    showAlert(patientCreateError, "");
    const payload = {
      fullName: document.getElementById("pc-fullName").value.trim(),
      phone: document.getElementById("pc-phone").value.trim(),
      email: document.getElementById("pc-email").value.trim() || null,
      dateOfBirth: document.getElementById("pc-dob").value || null,
      gender: document.getElementById("pc-gender").value || null,
      address: document.getElementById("pc-address").value.trim() || null,
    };
    if (!payload.fullName || !payload.phone) {
      showAlert(patientCreateError, "Full name and phone are required.");
      return;
    }
    pcSubmitBtn.disabled = true;
    try {
      const created = await api.post("/api/v1/patients", payload);
      patientCreateForm.reset();
      patientCreateForm.hidden = true;
      await loadPatients();
      await selectPatient(created.id);
    } catch (err) {
      showAlert(patientCreateError, err?.message || "Could not create patient.");
    } finally {
      pcSubmitBtn.disabled = false;
    }
  });

  patientsTbody.addEventListener("click", (event) => {
    const btn = event.target.closest("button[data-select-patient]");
    if (!btn) return;
    selectPatient(btn.dataset.selectPatient);
  });

  async function selectPatient(patientId) {
    selectedPatientId = patientId;
    patientDetailEmpty.hidden = true;
    patientDetailPane.hidden = false;
    showAlert(patientDetailError, "");

    try {
      const [patient, currentConsents, history] = await Promise.all([
        api.get(`/api/v1/patients/${encodeURIComponent(patientId)}`),
        api.get(`/api/v1/patients/${encodeURIComponent(patientId)}/consents/current`),
        api.get(`/api/v1/patients/${encodeURIComponent(patientId)}/consents`),
      ]);

      document.getElementById("pd-fullName").value = patient.fullName || "";
      document.getElementById("pd-phone").value = patient.phone || "";
      document.getElementById("pd-email").value = patient.email || "";
      document.getElementById("pd-dob").value = patient.dateOfBirth || "";
      document.getElementById("pd-gender").value = patient.gender || "";
      document.getElementById("pd-address").value = patient.address || "";

      renderConsents(currentConsents, history);
    } catch (err) {
      showAlert(patientDetailError, err?.message || "Failed to load patient details.");
    }
  }

  function renderConsents(currentList, historyList) {
    const currentMap = new Map();
    (Array.isArray(currentList) ? currentList : []).forEach((c) => currentMap.set(c.consentType, c));

    consentCurrentList.innerHTML = CONSENT_TYPES.map((ct) => {
      const record = currentMap.get(ct.key);
      const statusBadge = record
        ? `<span class="status-pill ${record.granted ? "status-granted" : "status-withdrawn"}">${record.granted ? "GRANTED" : "WITHDRAWN"}</span>`
        : `<span class="status-pill status-neutral">NOT RECORDED</span>`;
      return `
        <div class="kv-row" style="align-items: center;">
          <div>
            <strong>${api.escapeHtml(ct.label)}</strong>
            <div style="margin-top: 0.2rem;">${statusBadge}</div>
          </div>
          <div class="table-actions">
            <button type="button" class="btn btn-primary btn-xs" data-consent-type="${ct.key}" data-granted="true">Grant</button>
            <button type="button" class="btn btn-danger btn-xs" data-consent-type="${ct.key}" data-granted="false">Withdraw</button>
          </div>
        </div>
      `;
    }).join("");

    const hist = Array.isArray(historyList) ? historyList : [];
    if (hist.length === 0) {
      consentHistoryList.textContent = "No consent history recorded.";
    } else {
      consentHistoryList.innerHTML = hist
        .slice(0, 8)
        .map(
          (h) => `
          <div class="kv-row">
            <span>${api.escapeHtml(h.consentType)} — <strong>${h.granted ? "Granted" : "Withdrawn"}</strong></span>
            <span>${api.escapeHtml(api.formatDateTimeIST(h.recordedAt))}</span>
          </div>`
        )
        .join("");
    }
  }

  consentCurrentList.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-consent-type]");
    if (!btn || !selectedPatientId) return;
    btn.disabled = true;
    try {
      await api.post(`/api/v1/patients/${encodeURIComponent(selectedPatientId)}/consents`, {
        consentType: btn.dataset.consentType,
        granted: btn.dataset.granted === "true",
      });
      await selectPatient(selectedPatientId);
      showAlert(dashboardAlert, "Consent record saved.", "success");
    } catch (err) {
      showAlert(patientDetailError, err?.message || "Could not record consent.");
      btn.disabled = false;
    }
  });

  patientUpdateForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!selectedPatientId) return;
    showAlert(patientDetailError, "");
    pdSaveBtn.disabled = true;
    try {
      await api.patch(`/api/v1/patients/${encodeURIComponent(selectedPatientId)}`, {
        fullName: document.getElementById("pd-fullName").value.trim(),
        phone: document.getElementById("pd-phone").value.trim(),
        email: document.getElementById("pd-email").value.trim() || null,
        dateOfBirth: document.getElementById("pd-dob").value || null,
        gender: document.getElementById("pd-gender").value || null,
        address: document.getElementById("pd-address").value.trim() || null,
      });
      showAlert(dashboardAlert, "Patient updated.", "success");
      await loadPatients();
    } catch (err) {
      showAlert(patientDetailError, err?.message || "Could not update patient.");
    } finally {
      pdSaveBtn.disabled = false;
    }
  });

  // Auth handlers
  loginForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    showAlert(loginError, "");
    const username = loginUsername.value.trim();
    const password = loginPassword.value;
    if (!username || !password) {
      showAlert(loginError, "Username and password are required.");
      return;
    }
    loginSubmitBtn.disabled = true;
    loginSubmitBtn.textContent = "Signing in...";
    try {
      const result = await auth.login({ username, password, expectedRole: EXPECTED_ROLE });
      if (!result.ok && result.roleMismatch) {
        showAlert(
          loginError,
          `Access denied: your account has role ${result.actualRole}, which cannot access the Staff portal.`
        );
        return;
      }
      loginPassword.value = "";
      showDashboard(result.user);
    } catch (err) {
      showAlert(loginError, err?.message || "Login failed.");
    } finally {
      loginSubmitBtn.disabled = false;
      loginSubmitBtn.textContent = "Sign In to Staff Portal";
    }
  });

  logoutBtn.addEventListener("click", async () => {
    await auth.logout();
    showLoginGate("");
  });

  api.onAuthExpired(() => {
    showLoginGate("Your session has expired. Please sign in again.");
  });

  auth.initPortalAuth({
    expectedRole: EXPECTED_ROLE,
    onAuthenticated: showDashboard,
    onUnauthenticated: () => showLoginGate(""),
    onRoleMismatch: (user) => {
      showLoginGate(`Access denied: signed-in role ${user?.role || "unknown"} cannot access the Staff portal.`);
    },
  });
})();
