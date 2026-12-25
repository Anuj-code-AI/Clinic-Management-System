(() => {
  const api = window.ClinicApi;
  const auth = window.ClinicAuth;
  const ui = window.ClinicPortalUI;

  const EXPECTED_ROLE = "ADMIN";
  const AUDIT_POLL_MS = 8000;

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

  const tabBtns = Array.from(document.querySelectorAll(".sidebar-nav-btn[data-tab]"));
  const tabPanels = {
    users: document.getElementById("tab-users"),
    patients: document.getElementById("tab-patients"),
    audit: document.getElementById("tab-audit"),
  };

  // KPIs
  const adminKpiTotal = document.getElementById("admin-kpi-total");
  const adminKpiActive = document.getElementById("admin-kpi-active");
  const adminKpiDoctors = document.getElementById("admin-kpi-doctors");
  const adminKpiStaff = document.getElementById("admin-kpi-staff");

  // Confirm modal
  const confirmModal = document.getElementById("confirm-modal");
  const confirmModalTitle = document.getElementById("confirm-modal-title");
  const confirmModalMessage = document.getElementById("confirm-modal-message");
  const confirmModalCancel = document.getElementById("confirm-modal-cancel");
  const confirmModalOk = document.getElementById("confirm-modal-ok");

  // Patient Activation
  const adminPatientsRefreshBtn = document.getElementById("admin-patients-refresh-btn");
  const adminPatientSearch = document.getElementById("admin-patient-search");
  const adminPatientActiveFilter = document.getElementById("admin-patient-active-filter");
  const adminPatientSearchBtn = document.getElementById("admin-patient-search-btn");
  const adminPatientsState = document.getElementById("admin-patients-state");
  const adminPatientsTableWrap = document.getElementById("admin-patients-table-wrap");
  const adminPatientsTbody = document.getElementById("admin-patients-tbody");
  const adminPatientsPagination = document.getElementById("admin-patients-pagination");
  const adminPatientsPageInfo = document.getElementById("admin-patients-page-info");
  const adminPatientsPrevBtn = document.getElementById("admin-patients-prev-btn");
  const adminPatientsNextBtn = document.getElementById("admin-patients-next-btn");

  // Users
  const usersRefreshBtn = document.getElementById("users-refresh-btn");
  const usersSearchInput = document.getElementById("users-search");
  const usersRoleFilter = document.getElementById("users-role-filter");
  const usersStatusFilter = document.getElementById("users-status-filter");
  const usersState = document.getElementById("users-state");
  const usersTableWrap = document.getElementById("users-table-wrap");
  const usersTbody = document.getElementById("users-tbody");
  const userCreateError = document.getElementById("user-create-error");
  const userCreateForm = document.getElementById("user-create-form");
  const cuSubmitBtn = document.getElementById("cu-submit-btn");

  const tempPasswordBox = document.getElementById("temp-password-box");
  const tpUsername = document.getElementById("tp-username");
  const tpValue = document.getElementById("tp-value");
  const tpCopyBtn = document.getElementById("tp-copy-btn");
  const tpDismissBtn = document.getElementById("tp-dismiss-btn");

  // Audit
  const auditLastUpdated = document.getElementById("audit-last-updated");
  const auditPollToggle = document.getElementById("audit-poll-toggle");
  const auditRefreshBtn = document.getElementById("audit-refresh-btn");
  const auditFilterForm = document.getElementById("audit-filter-form");
  const auditActorInput = document.getElementById("audit-f-actor");
  const auditActionInput = document.getElementById("audit-f-action");
  const auditEntityTypeInput = document.getElementById("audit-f-entity-type");
  const auditEntityIdInput = document.getElementById("audit-f-entity-id");
  const auditFromInput = document.getElementById("audit-f-from");
  const auditToInput = document.getElementById("audit-f-to");
  const auditSizeSelect = document.getElementById("audit-f-size");
  const auditClearBtn = document.getElementById("audit-f-clear");
  const auditFilterError = document.getElementById("audit-filter-error");
  const auditState = document.getElementById("audit-state");
  const auditTableWrap = document.getElementById("audit-table-wrap");
  const auditTbody = document.getElementById("audit-tbody");
  const auditPagination = document.getElementById("audit-pagination");
  const auditPageInfo = document.getElementById("audit-page-info");
  const auditPrevBtn = document.getElementById("audit-prev-btn");
  const auditNextBtn = document.getElementById("audit-next-btn");
  const auditDetailModal = document.getElementById("audit-detail-modal");
  const auditModalClose = document.getElementById("audit-modal-close");

  let activeTab = "users";
  let auditPollTimer = null;
  let auditPollingEnabled = true;
  let auditPage = 0;
  let auditTotalPages = 1;
  let cachedAuditRows = [];
  let cachedUsers = [];
  let adminPatientPage = 0;
  let adminPatientTotalPages = 1;
  let confirmResolver = null;

  function askConfirm({ title, message, confirmLabel = "Confirm", danger = false }) {
    confirmModalTitle.textContent = title;
    confirmModalMessage.textContent = message;
    confirmModalOk.textContent = confirmLabel;
    confirmModalOk.className = `btn ${danger ? "btn-danger" : "btn-primary"} btn-xs`;
    confirmModal.hidden = false;
    confirmModalOk.focus();
    return new Promise((resolve) => {
      confirmResolver = resolve;
    });
  }

  function closeConfirm(result) {
    confirmModal.hidden = true;
    if (confirmResolver) {
      const fn = confirmResolver;
      confirmResolver = null;
      fn(result);
    }
  }

  confirmModalCancel.addEventListener("click", () => closeConfirm(false));
  confirmModalOk.addEventListener("click", () => closeConfirm(true));

  function showAlert(el, message, type = "error") {
    if (!el) return;
    if (!message) {
      el.hidden = true;
      el.textContent = "";
      return;
    }
    el.className = `alert alert-${type}`;
    el.textContent = message;
    el.hidden = false;
  }

  function notify(message, type = "info") {
    if (ui) {
      ui.showToast(message, type);
    } else {
      showAlert(dashboardAlert, message, type);
    }
  }

  function showLoginGate(message = "") {
    stopAuditPolling();
    clearTempPassword();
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
    const name = user.username || "Admin";
    navUserAvatar.textContent = name.charAt(0).toUpperCase();
    navUserName.textContent = name;
    navUserRole.textContent = user.role;

    loadUsers();
  }

  function clearTempPassword() {
    tempPasswordBox.hidden = true;
    tpUsername.textContent = "—";
    tpValue.textContent = "";
  }

  function startAuditPolling() {
    stopAuditPolling();
    if (!auditPollingEnabled) return;
    auditPollTimer = setInterval(() => {
      if (!document.hidden && activeTab === "audit" && !dashboard.hidden && auditPollingEnabled) {
        loadAuditLogs({ silent: true });
      }
    }, AUDIT_POLL_MS);
  }

  function stopAuditPolling() {
    if (auditPollTimer) {
      clearInterval(auditPollTimer);
      auditPollTimer = null;
    }
  }

  tabBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      activeTab = btn.dataset.tab;
      tabBtns.forEach((b) => b.classList.toggle("active", b === btn));
      Object.entries(tabPanels).forEach(([key, panel]) => {
        panel.hidden = key !== activeTab;
      });
      if (activeTab === "users") {
        stopAuditPolling();
        loadUsers();
      } else if (activeTab === "patients") {
        stopAuditPolling();
        loadAdminPatients();
      } else if (activeTab === "audit") {
        loadAuditLogs();
        startAuditPolling();
      }
    });
  });

  // Users
  function renderUsers() {
    const q = (usersSearchInput?.value || "").trim().toLowerCase();
    const roleFilter = usersRoleFilter?.value || "";
    const statusFilter = usersStatusFilter?.value || "";

    const filtered = cachedUsers.filter((u) => {
      if (roleFilter && u.role !== roleFilter) return false;
      if (statusFilter === "true" && !u.active) return false;
      if (statusFilter === "false" && u.active) return false;
      if (q) {
        const hay = `${u.username || ""} ${u.email || ""}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    if (filtered.length === 0) {
      if (ui) {
        ui.renderEmpty(usersState, "No users match the current filters.", "Try clearing search or role filters.");
      } else {
        usersState.textContent = "No users found.";
        usersState.hidden = false;
      }
      usersTableWrap.hidden = true;
      return;
    }

    usersTbody.innerHTML = filtered
      .map(
        (u) => `
        <tr>
          <td><strong>${api.escapeHtml(u.username)}</strong></td>
          <td>${api.escapeHtml(u.email)}</td>
          <td><span class="portal-role-badge">${api.escapeHtml(u.role)}</span></td>
          <td><span class="status-pill ${u.active ? "status-active" : "status-inactive"}">${u.active ? "Active" : "Inactive"}</span></td>
          <td>${api.escapeHtml(api.formatDateTimeIST(u.createdAt))}</td>
          <td>
            <button type="button" class="btn ${u.active ? "btn-danger" : "btn-primary"} btn-xs"
              data-user-toggle="${api.escapeHtml(u.id)}"
              data-username="${api.escapeHtml(u.username)}"
              data-next-active="${!u.active}">
              ${u.active ? "Deactivate user" : "Activate user"}
            </button>
          </td>
        </tr>`
      )
      .join("");
    usersState.hidden = true;
    usersTableWrap.hidden = false;
  }

  async function loadUsers() {
    if (ui) {
      ui.renderLoading(usersState, "Loading users...");
    } else {
      usersState.textContent = "Loading users...";
      usersState.hidden = false;
    }
    usersTableWrap.hidden = true;
    try {
      const list = await api.get("/api/v1/admin/users");
      cachedUsers = Array.isArray(list) ? list : [];
      if (adminKpiTotal) adminKpiTotal.textContent = String(cachedUsers.length);
      if (adminKpiActive) adminKpiActive.textContent = String(cachedUsers.filter((u) => u.active).length);
      if (adminKpiDoctors) adminKpiDoctors.textContent = String(cachedUsers.filter((u) => u.role === "DOCTOR").length);
      if (adminKpiStaff) adminKpiStaff.textContent = String(cachedUsers.filter((u) => u.role === "STAFF").length);
      renderUsers();
    } catch (err) {
      if (ui) {
        ui.renderError(usersState, err?.message || "Failed to load users.");
      } else {
        usersState.textContent = err?.message || "Failed to load users.";
      }
    }
  }

  usersRefreshBtn.addEventListener("click", loadUsers);
  if (usersSearchInput) usersSearchInput.addEventListener("input", renderUsers);
  if (usersRoleFilter) usersRoleFilter.addEventListener("change", renderUsers);
  if (usersStatusFilter) usersStatusFilter.addEventListener("change", renderUsers);

  usersTbody.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-user-toggle]");
    if (!btn) return;
    const id = btn.dataset.userToggle;
    const username = btn.dataset.username;
    const nextActive = btn.dataset.nextActive === "true";

    if (!nextActive) {
      const confirmed = await askConfirm({
        title: "Deactivate User Account",
        message: `Deactivate user "${username}"? They will no longer be able to sign in.`,
        confirmLabel: "Deactivate",
        danger: true,
      });
      if (!confirmed) return;
    }

    btn.disabled = true;
    try {
      await api.patch(`/api/v1/admin/users/${encodeURIComponent(id)}/active?value=${nextActive}`);
      notify(`User ${username} ${nextActive ? "activated" : "deactivated"}.`, "success");
      await loadUsers();
    } catch (err) {
      notify(err?.message || "Could not update user status.", "error");
      btn.disabled = false;
    }
  });

  userCreateForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    showAlert(userCreateError, "");
    clearTempPassword();

    const payload = {
      username: document.getElementById("cu-username").value.trim(),
      email: document.getElementById("cu-email").value.trim(),
      role: document.getElementById("cu-role").value,
    };

    if (!payload.username || payload.username.length < 3 || !payload.email) {
      showAlert(userCreateError, "Username (min 3 characters) and valid email are required.");
      return;
    }

    cuSubmitBtn.disabled = true;
    try {
      const created = await api.post("/api/v1/admin/users", payload);
      userCreateForm.reset();
      if (created && created.temporaryPassword) {
        tpUsername.textContent = created.username;
        tpValue.textContent = created.temporaryPassword;
        tempPasswordBox.hidden = false;
      }
      notify(`User ${created.username} created.`, "success");
      await loadUsers();
    } catch (err) {
      showAlert(userCreateError, err?.message || "Could not create user.");
    } finally {
      cuSubmitBtn.disabled = false;
    }
  });

  tpCopyBtn.addEventListener("click", async () => {
    const val = tpValue.textContent;
    if (!val) return;
    try {
      await navigator.clipboard.writeText(val);
      tpCopyBtn.textContent = "Copied";
      setTimeout(() => {
        tpCopyBtn.textContent = "Copy";
      }, 1500);
    } catch {
      tpCopyBtn.textContent = "Copy failed";
    }
  });

  tpDismissBtn.addEventListener("click", clearTempPassword);

  // Audit logs
  function auditActionBadgeClass(action) {
    const a = String(action || "").toUpperCase();
    if (a.includes("FAIL") || a.includes("DEACTIVATE") || a.includes("DENIED") || a.includes("VOID") || a.includes("CANCEL")) {
      return "status-cancelled";
    }
    if (a.includes("CREATE") || a.includes("ACTIVATE") || a.includes("LOGIN") || a.includes("FINALIZE")) {
      return "status-completed";
    }
    return "status-neutral";
  }

  function renderAuditRows() {
    const rows = cachedAuditRows;

    if (rows.length === 0) {
      if (ui) {
        ui.renderEmpty(auditState, "No audit log entries match the current filters.", "Try adjusting or clearing your server-side filters.");
      } else {
        auditState.textContent = "No audit log entries match the current filters.";
        auditState.hidden = false;
      }
      auditTableWrap.hidden = true;
      return;
    }

    auditTbody.innerHTML = rows
      .map((r, idx) => {
        const rawDetails = r.details || "—";
        const preview = rawDetails.length > 72 ? `${rawDetails.slice(0, 72)}…` : rawDetails;
        return `
        <tr>
          <td>${api.escapeHtml(api.formatDateTimeIST(r.createdAt))}</td>
          <td>${api.escapeHtml(r.actorUsername || "—")}</td>
          <td><span class="status-pill ${auditActionBadgeClass(r.action)}">${api.escapeHtml(r.action)}</span></td>
          <td class="mono">${api.escapeHtml(r.entityType || "—")}${r.entityId ? ` (${api.escapeHtml(r.entityId)})` : ""}</td>
          <td class="mono">${api.escapeHtml(r.ipAddress || "—")}</td>
          <td>
            <div class="table-actions" style="align-items: center;">
              <span>${api.escapeHtml(preview)}</span>
              <button type="button" class="btn btn-secondary btn-xs" data-audit-detail="${idx}">Inspect</button>
            </div>
          </td>
        </tr>`;
      })
      .join("");
    auditState.hidden = true;
    auditTableWrap.hidden = false;
  }

  function openAuditDetail(row) {
    if (!row || !auditDetailModal) return;
    const actionEl = document.getElementById("audit-modal-action");
    actionEl.textContent = row.action || "—";
    actionEl.className = `status-pill ${auditActionBadgeClass(row.action)}`;
    document.getElementById("audit-modal-time").textContent = api.formatDateTimeIST(row.createdAt);
    document.getElementById("audit-modal-actor").textContent = row.actorUsername || "—";
    document.getElementById("audit-modal-entity").textContent = `${row.entityType || "—"}${row.entityId ? ` (${row.entityId})` : ""}`;
    document.getElementById("audit-modal-ip").textContent = row.ipAddress || "—";
    document.getElementById("audit-modal-details").textContent = row.details || "No additional details recorded.";
    auditDetailModal.hidden = false;
    if (auditModalClose) auditModalClose.focus();
  }

  auditTbody.addEventListener("click", (event) => {
    const btn = event.target.closest("button[data-audit-detail]");
    if (!btn) return;
    const row = cachedAuditRows[Number(btn.dataset.auditDetail)];
    if (row) openAuditDetail(row);
  });

  if (auditModalClose) {
    auditModalClose.addEventListener("click", () => {
      auditDetailModal.hidden = true;
    });
  }

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      if (auditDetailModal && !auditDetailModal.hidden) {
        auditDetailModal.hidden = true;
      } else if (!confirmModal.hidden) {
        closeConfirm(false);
      }
    }
  });

  function buildAuditQueryParams() {
    showAlert(auditFilterError, "");
    const rawSize = Number(auditSizeSelect?.value || 50);
    const clampedSize = Math.min(200, Math.max(1, Number.isFinite(rawSize) ? rawSize : 50));

    const params = new URLSearchParams({
      page: String(auditPage),
      size: String(clampedSize),
      sort: "createdAt,desc",
    });

    const actor = auditActorInput?.value.trim() || "";
    const action = auditActionInput?.value.trim() || "";
    const entityType = auditEntityTypeInput?.value.trim() || "";
    const entityId = auditEntityIdInput?.value.trim() || "";
    const fromRaw = auditFromInput?.value || "";
    const toRaw = auditToInput?.value || "";

    if (actor) params.set("actorUsername", actor);
    if (action) params.set("action", action);
    if (entityType) params.set("entityType", entityType);
    if (entityId) params.set("entityId", entityId);

    let fromDate = null;
    let toDate = null;
    if (fromRaw) {
      fromDate = new Date(fromRaw);
      if (Number.isNaN(fromDate.getTime())) {
        throw new Error("Invalid 'From' date/time.");
      }
      params.set("from", fromDate.toISOString());
    }
    if (toRaw) {
      toDate = new Date(toRaw);
      if (Number.isNaN(toDate.getTime())) {
        throw new Error("Invalid 'To' date/time.");
      }
      params.set("to", toDate.toISOString());
    }
    if (fromDate && toDate && !(fromDate.getTime() < toDate.getTime())) {
      throw new Error("'From' date/time must be strictly before 'To' date/time.");
    }

    return params;
  }

  async function loadAuditLogs({ silent = false } = {}) {
    let params;
    try {
      params = buildAuditQueryParams();
    } catch (validationErr) {
      showAlert(auditFilterError, validationErr.message, "error");
      return;
    }

    if (!silent) {
      if (ui) {
        ui.renderLoading(auditState, "Loading audit logs...");
      } else {
        auditState.textContent = "Loading audit logs...";
        auditState.hidden = false;
      }
      auditTableWrap.hidden = true;
    }

    try {
      const pageData = await api.get(`/api/v1/admin/audit-logs?${params.toString()}`);
      cachedAuditRows = Array.isArray(pageData?.content) ? pageData.content : [];
      auditTotalPages = Math.max(Number(pageData?.totalPages) || 1, 1);
      auditLastUpdated.textContent = `Updated ${api.formatDateTimeIST(new Date().toISOString())}`;

      auditPagination.hidden = false;
      auditPageInfo.textContent = `Page ${auditPage + 1} of ${auditTotalPages} (${pageData?.totalElements ?? cachedAuditRows.length} total)`;
      auditPrevBtn.disabled = auditPage <= 0;
      auditNextBtn.disabled = auditPage >= auditTotalPages - 1;

      renderAuditRows();
    } catch (err) {
      showAlert(auditFilterError, err?.message || "Failed to load audit logs.", "error");
      if (ui) {
        ui.renderError(auditState, err?.message || "Failed to load audit logs.");
      } else {
        auditState.textContent = err?.message || "Failed to load audit logs.";
        auditState.hidden = false;
      }
      auditTableWrap.hidden = true;
    }
  }

  if (auditFilterForm) {
    auditFilterForm.addEventListener("submit", (event) => {
      event.preventDefault();
      auditPage = 0;
      loadAuditLogs();
    });
  }
  if (auditSizeSelect) {
    auditSizeSelect.addEventListener("change", () => {
      auditPage = 0;
      loadAuditLogs();
    });
  }
  if (auditClearBtn) {
    auditClearBtn.addEventListener("click", () => {
      if (auditFilterForm) auditFilterForm.reset();
      if (auditSizeSelect) auditSizeSelect.value = "50";
      showAlert(auditFilterError, "");
      auditPage = 0;
      loadAuditLogs();
    });
  }
  auditRefreshBtn.addEventListener("click", () => loadAuditLogs());
  auditPrevBtn.addEventListener("click", () => {
    if (auditPage > 0) {
      auditPage -= 1;
      loadAuditLogs();
    }
  });
  auditNextBtn.addEventListener("click", () => {
    if (auditPage < auditTotalPages - 1) {
      auditPage += 1;
      loadAuditLogs();
    }
  });

  auditPollToggle.addEventListener("click", () => {
    auditPollingEnabled = !auditPollingEnabled;
    auditPollToggle.textContent = auditPollingEnabled ? "Pause Auto-Refresh" : "Resume Auto-Refresh";
    if (auditPollingEnabled) {
      startAuditPolling();
    } else {
      stopAuditPolling();
    }
  });

  // Patient Activation
  async function loadAdminPatients() {
    if (ui) {
      ui.renderLoading(adminPatientsState, "Loading patients...");
    } else {
      adminPatientsState.textContent = "Loading patients...";
      adminPatientsState.hidden = false;
    }
    adminPatientsTableWrap.hidden = true;
    if (adminPatientsPagination) adminPatientsPagination.hidden = true;

    const params = new URLSearchParams({ page: String(adminPatientPage), size: "25" });
    const q = adminPatientSearch.value.trim();
    if (q) params.set("search", q);
    if (adminPatientActiveFilter.value !== "") params.set("active", adminPatientActiveFilter.value);

    try {
      const page = await api.get(`/api/v1/patients?${params.toString()}`);
      const list = Array.isArray(page?.content) ? page.content : [];
      adminPatientTotalPages = Math.max(1, Number(page?.totalPages || 1));
      if (list.length === 0) {
        if (ui) {
          ui.renderEmpty(adminPatientsState, "No patients match the current filters.", "Try clearing search or status filters.");
        } else {
          adminPatientsState.textContent = "No patients match the current filters.";
        }
        return;
      }
      adminPatientsTbody.innerHTML = list
        .map(
          (p) => `
          <tr>
            <td><strong>${api.escapeHtml(p.fullName)}</strong></td>
            <td class="mono">${api.escapeHtml(p.phone)}</td>
            <td>${api.escapeHtml(p.email || "—")}</td>
            <td><span class="status-pill ${p.active ? "status-active" : "status-inactive"}">${p.active ? "Active" : "Inactive"}</span></td>
            <td>
              ${
                p.active
                  ? `<button type="button" class="btn btn-danger btn-xs" data-patient-toggle="deactivate" data-id="${api.escapeHtml(p.id)}" data-name="${api.escapeHtml(p.fullName)}">Deactivate</button>`
                  : `<button type="button" class="btn btn-primary btn-xs" data-patient-toggle="activate" data-id="${api.escapeHtml(p.id)}" data-name="${api.escapeHtml(p.fullName)}">Activate</button>`
              }
            </td>
          </tr>`
        )
        .join("");
      adminPatientsState.hidden = true;
      adminPatientsTableWrap.hidden = false;
      if (adminPatientsPagination) {
        adminPatientsPageInfo.textContent = `Page ${adminPatientPage + 1} of ${adminPatientTotalPages} (${page?.totalElements ?? list.length} total)`;
        adminPatientsPrevBtn.disabled = adminPatientPage <= 0;
        adminPatientsNextBtn.disabled = adminPatientPage >= adminPatientTotalPages - 1;
        adminPatientsPagination.hidden = adminPatientTotalPages <= 1;
      }
    } catch (err) {
      if (ui) {
        ui.renderError(adminPatientsState, err?.message || "Failed to load patients.");
      } else {
        adminPatientsState.textContent = err?.message || "Failed to load patients.";
      }
    }
  }

  adminPatientsRefreshBtn.addEventListener("click", loadAdminPatients);
  adminPatientSearchBtn.addEventListener("click", () => {
    adminPatientPage = 0;
    loadAdminPatients();
  });
  adminPatientSearch.addEventListener("keydown", (event) => {
    if (event.key === "Enter") {
      event.preventDefault();
      adminPatientPage = 0;
      loadAdminPatients();
    }
  });
  adminPatientActiveFilter.addEventListener("change", () => {
    adminPatientPage = 0;
    loadAdminPatients();
  });
  if (adminPatientsPrevBtn) {
    adminPatientsPrevBtn.addEventListener("click", () => {
      if (adminPatientPage > 0) {
        adminPatientPage -= 1;
        loadAdminPatients();
      }
    });
  }
  if (adminPatientsNextBtn) {
    adminPatientsNextBtn.addEventListener("click", () => {
      if (adminPatientPage < adminPatientTotalPages - 1) {
        adminPatientPage += 1;
        loadAdminPatients();
      }
    });
  }

  adminPatientsTbody.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-patient-toggle]");
    if (!btn) return;
    const action = btn.dataset.patientToggle;
    const id = btn.dataset.id;
    const name = btn.dataset.name;

    const confirmed = await askConfirm({
      title: action === "activate" ? "Activate Patient" : "Deactivate Patient",
      message: `${action === "activate" ? "Reactivate" : "Deactivate"} patient record for ${name}?`,
      confirmLabel: action === "activate" ? "Activate" : "Deactivate",
      danger: action === "deactivate",
    });
    if (!confirmed) return;

    btn.disabled = true;
    try {
      await api.patch(`/api/v1/patients/${encodeURIComponent(id)}/${action}`);
      notify(`Patient ${name} ${action}d.`, "success");
      await loadAdminPatients();
    } catch (err) {
      notify(err?.message || "Failed to update patient status.", "error");
      btn.disabled = false;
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
          `Access denied: your account has role ${result.actualRole}, which cannot access the Admin portal.`
        );
        return;
      }
      loginPassword.value = "";
      showDashboard(result.user);
    } catch (err) {
      showAlert(loginError, err?.message || "Login failed.");
    } finally {
      loginSubmitBtn.disabled = false;
      loginSubmitBtn.textContent = "Sign In to Admin Portal";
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
      showLoginGate(`Access denied: signed-in role ${user?.role || "unknown"} cannot access the Admin portal.`);
    },
  });
})();
