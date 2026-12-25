(() => {
  const api = window.ClinicApi;
  const auth = window.ClinicAuth;
  const ui = window.ClinicPortalUI;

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
    stock: document.getElementById("tab-stock"),
  };

  let stockController = null;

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
  const activeQueueCount = document.getElementById("active-queue-count");
  const reservedTableWrap = document.getElementById("reserved-table-wrap");
  const reservedTbody = document.getElementById("reserved-tbody");
  const reservedQueueCount = document.getElementById("reserved-queue-count");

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
  const patientsPagination = document.getElementById("patients-pagination");
  const patientsPageInfo = document.getElementById("patients-page-info");
  const patientsPrevBtn = document.getElementById("patients-prev-btn");
  const patientsNextBtn = document.getElementById("patients-next-btn");
  const patientBackToQueueBtn = document.getElementById("patient-back-to-queue-btn");
  const patientDetailEmpty = document.getElementById("patient-detail-empty");
  const patientDetailPane = document.getElementById("patient-detail-pane");
  const patientDetailError = document.getElementById("patient-detail-error");
  const patientUpdateForm = document.getElementById("patient-update-form");
  const pdSaveBtn = document.getElementById("pd-save-btn");
  const consentCurrentList = document.getElementById("consent-current-list");
  const consentHistoryList = document.getElementById("consent-history-list");
  const queueQuickChips = document.getElementById("queue-quick-chips");
  const walkinGotoQueueBtn = document.getElementById("walkin-goto-queue-btn");

  // Dispense modal
  const dispenseModal = document.getElementById("staff-dispense-modal");
  const dispenseModalSubtitle = document.getElementById("dispense-modal-subtitle");
  const dispenseModalStatus = document.getElementById("dispense-modal-status");
  const dispenseModalError = document.getElementById("dispense-modal-error");
  const dispenseModalInfo = document.getElementById("dispense-modal-info");
  const dispenseModalState = document.getElementById("dispense-modal-state");
  const dispenseItemsList = document.getElementById("dispense-items-list");
  const dispenseModalClose = document.getElementById("dispense-modal-close");

  const staffConfirmModal = document.getElementById("staff-confirm-modal");
  const staffConfirmTitle = document.getElementById("staff-confirm-title");
  const staffConfirmMessage = document.getElementById("staff-confirm-message");
  const staffConfirmCancel = document.getElementById("staff-confirm-cancel");
  const staffConfirmOk = document.getElementById("staff-confirm-ok");

  const CONSENT_TYPES = [
    { key: "WHATSAPP_PRESCRIPTION_DELIVERY", label: "WhatsApp Prescription Delivery" },
    { key: "DATA_PROCESSING", label: "Data Processing" },
    { key: "TESTIMONIAL_PUBLICATION", label: "Testimonial Publication" },
  ];

  let pollTimer = null;
  let sseClient = null;
  let activeTab = "queue";
  let pendingCancelId = null;
  let selectedPatientId = null;
  let patientPage = 0;
  let patientTotalPages = 1;
  let walkInSubmitting = false;
  let openedPatientFromQueue = false;
  let staffStockItems = [];
  let activeDispenseQueueEntryId = null;
  let activeStaffPrescription = null;
  let dispenseInFlight = false;
  let staffConfirmResolver = null;
  const openHistoryItemIds = new Set();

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

  function statusPillClass(status) {
    const s = String(status || "").toLowerCase();
    if (s === "reserved") return "status-reserved";
    if (s === "waiting") return "status-waiting";
    if (s === "in_consultation") return "status-in-progress";
    if (s === "completed") return "status-completed";
    if (s === "cancelled" || s === "expired") return "status-cancelled";
    if (s === "skipped") return "status-skipped";
    return "status-neutral";
  }

  function formatQueueStatusLabel(status) {
    if (status === "RESERVED") return "RESERVED · Awaiting Check-In";
    if (status === "WAITING") return "WAITING · Checked In";
    return status || "—";
  }

  function syncQueueChips(statusValue) {
    if (!queueQuickChips) return;
    const val = statusValue || "";
    queueQuickChips.querySelectorAll("button[data-queue-chip]").forEach((btn) => {
      btn.classList.toggle("active", (btn.dataset.queueChip || "") === val);
    });
  }

  function showLoginGate(message = "") {
    stopPolling();
    stopSse();
    if (ui) ui.setConnectionStatus(null);
    dashboard.hidden = true;
    authLoading.hidden = true;
    navUserPill.hidden = true;
    authGate.hidden = false;
    showAlert(loginError, message, "error");
  }

  function startSse() {
    if (!window.ClinicSse) return;
    if (!sseClient) {
      sseClient = window.ClinicSse.createClinicSseClient({
        onStatusChange: (state, label) => {
          if (ui) ui.setConnectionStatus(state, label);
        },
        onEvent: ({ type }) => {
          if (dashboard.hidden) return;
          if (type === "RESYNC_REQUIRED") {
            loadQueue({ silent: true });
            if (activeTab === "patients") loadPatients();
            if (stockController) stockController.handleSseStockUpdated();
            return;
          }
          if (type === "STOCK_UPDATED") {
            if (stockController) stockController.handleSseStockUpdated();
            if (dispenseModal && !dispenseModal.hidden) {
              refreshStaffDispenseModalOnStockUpdate();
            }
            return;
          }
          if (
            type === "WALK_IN_REGISTERED" ||
            type === "QUEUE_ENTRY_CHECKED_IN" ||
            type === "QUEUE_ENTRY_SKIPPED" ||
            type === "QUEUE_ENTRY_CANCELLED" ||
            type === "QUEUE_RESERVATION_EXPIRED" ||
            type === "CONSULTATION_STARTED" ||
            type === "CONSULTATION_COMPLETED"
          ) {
            loadQueue({ silent: true });
            return;
          }
          if (
            type === "PATIENT_CREATED" ||
            type === "PATIENT_UPDATED" ||
            type === "PATIENT_ACTIVATED" ||
            type === "PATIENT_DEACTIVATED"
          ) {
            if (activeTab === "patients") {
              loadPatients();
              if (selectedPatientId) selectPatient(selectedPatientId);
            }
          }
        },
      });
    }
    sseClient.start();
  }

  function stopSse() {
    if (sseClient) {
      sseClient.stop();
    }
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
    if (!stockController && window.ClinicStockUi && tabPanels.stock) {
      stockController = window.ClinicStockUi.mount(tabPanels.stock, {
        allowManualDispense: true,
        notify,
        onStockChanged: () => {
          if (dispenseModal && !dispenseModal.hidden && typeof refreshStaffDispenseModalOnStockUpdate === "function") {
            refreshStaffDispenseModalOnStockUpdate();
          }
        },
      });
    }
    loadQueue();
    loadPatients();
    startSse();
    startPolling();
  }

  function startPolling() {
    stopPolling();
    pollTimer = setInterval(() => {
      if (sseClient && sseClient.isLive()) return;
      if (!document.hidden && activeTab === "queue" && !dashboard.hidden) {
        loadQueue({ silent: true });
      }
    }, POLL_INTERVAL_MS);
  }

  window.addEventListener("beforeunload", stopSse);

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
    if (tabName === "stock" && stockController) stockController.refresh();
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

  function formatApptTime(entry) {
    if (!entry?.appointmentStartTime) return "—";
    const start = String(entry.appointmentStartTime).slice(0, 5);
    if (entry.appointmentEndTime) {
      return `${start}–${String(entry.appointmentEndTime).slice(0, 5)}`;
    }
    return start;
  }

  async function loadQueue({ silent = false } = {}) {
    if (!silent) {
      if (ui) {
        ui.renderLoading(queueState, "Loading queue...");
      } else {
        queueState.textContent = "Loading queue...";
        queueState.hidden = false;
      }
      queueTableWrap.hidden = true;
      if (reservedTableWrap) reservedTableWrap.hidden = true;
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
        if (ui) {
          ui.renderEmpty(queueState, "No queue entries match the current filters.", "Try clearing a filter or registering a walk-in.");
        } else {
          queueState.textContent = "No queue entries match the current filters.";
          queueState.hidden = false;
        }
        queueTableWrap.hidden = true;
        if (reservedTableWrap) reservedTableWrap.hidden = true;
        return;
      }

      const reservedItems = items.filter((e) => e.status === "RESERVED");
      const activeItems = items
        .filter((e) => e.status !== "RESERVED")
        .sort((a, b) => {
          const na = a.queueNumber != null ? Number(a.queueNumber) : Number.MAX_SAFE_INTEGER;
          const nb = b.queueNumber != null ? Number(b.queueNumber) : Number.MAX_SAFE_INTEGER;
          return na - nb;
        });

      if (activeQueueCount) activeQueueCount.textContent = `${activeItems.length} patient(s)`;
      if (reservedQueueCount) reservedQueueCount.textContent = `${reservedItems.length} reservation(s)`;

      queueTbody.innerHTML = activeItems
        .map((entry) => {
          const canSkip = entry.status === "WAITING";
          const canCancel = entry.status === "WAITING" || entry.status === "SKIPPED";
          const canDispense = entry.status === "COMPLETED";
          const arrivalDisplay = entry.checkedInAt
            ? api.formatDateTimeIST(entry.checkedInAt)
            : api.formatDateTimeIST(entry.createdAt);
          const tokenCell = entry.queueNumber != null
            ? `<span class="token-pill">#${api.escapeHtml(entry.queueNumber)}</span>`
            : `<span class="status-pill status-neutral">No Token</span>`;

          return `
            <tr>
              <td>${tokenCell}</td>
              <td><strong>${api.escapeHtml(entry.patientName)}</strong></td>
              <td class="mono">${api.escapeHtml(entry.patientPhone)}</td>
              <td>${api.escapeHtml(entry.source === "ONLINE_APPOINTMENT" ? "Online" : "Walk-In")}</td>
              <td class="mono">${api.escapeHtml(formatApptTime(entry))}</td>
              <td><span class="status-pill ${statusPillClass(entry.status)}">${api.escapeHtml(formatQueueStatusLabel(entry.status))}</span></td>
              <td>${api.escapeHtml(arrivalDisplay)}</td>
              <td>
                <div class="table-actions">
                  ${canSkip ? `<button type="button" class="btn btn-secondary btn-xs" data-action="skip" data-id="${api.escapeHtml(entry.id)}">Skip</button>` : ""}
                  ${canCancel ? `<button type="button" class="btn btn-danger btn-xs" data-action="cancel" data-id="${api.escapeHtml(entry.id)}">Cancel</button>` : ""}
                  ${canDispense ? `<button type="button" class="btn btn-primary btn-xs" data-dispense-queue="${api.escapeHtml(entry.id)}">Dispense / Rx</button>` : ""}
                  <button type="button" class="btn btn-secondary btn-xs" data-open-patient="${api.escapeHtml(entry.patientId)}">Patient</button>
                </div>
              </td>
            </tr>
          `;
        })
        .join("");

      if (reservedTbody) {
        reservedTbody.innerHTML = reservedItems
          .map((entry) => {
            return `
              <tr>
                <td class="mono">${api.escapeHtml(formatApptTime(entry))}</td>
                <td><strong>${api.escapeHtml(entry.patientName)}</strong></td>
                <td class="mono">${api.escapeHtml(entry.patientPhone)}</td>
                <td class="mono">${api.escapeHtml(entry.bookingReference || "—")}</td>
                <td><span class="status-pill status-reserved">Reserved · Not Arrived</span></td>
                <td>${api.escapeHtml(api.formatDateTimeIST(entry.createdAt))}</td>
                <td>
                  <div class="table-actions">
                    <button type="button" class="btn btn-primary btn-xs" data-action="check-in" data-id="${api.escapeHtml(entry.id)}">Check In</button>
                    <button type="button" class="btn btn-danger btn-xs" data-action="cancel" data-id="${api.escapeHtml(entry.id)}">Cancel</button>
                    <button type="button" class="btn btn-secondary btn-xs" data-open-patient="${api.escapeHtml(entry.patientId)}">Patient</button>
                  </div>
                </td>
              </tr>
            `;
          })
          .join("");
      }

      queueState.hidden = true;
      queueTableWrap.hidden = activeItems.length === 0;
      if (reservedTableWrap) reservedTableWrap.hidden = reservedItems.length === 0;
    } catch (err) {
      if (ui) {
        ui.renderError(queueState, err?.message || "Failed to load queue.");
      } else {
        queueState.textContent = err?.message || "Failed to load queue.";
        queueState.hidden = false;
      }
      queueTableWrap.hidden = true;
      if (reservedTableWrap) reservedTableWrap.hidden = true;
    }
  }

  async function handleQueueTableClick(event) {
    const dispenseBtn = event.target.closest("button[data-dispense-queue]");
    if (dispenseBtn) {
      await openStaffDispenseModal(dispenseBtn.dataset.dispenseQueue);
      return;
    }

    const openPatientBtn = event.target.closest("button[data-open-patient]");
    if (openPatientBtn) {
      const pid = openPatientBtn.dataset.openPatient;
      if (pid) {
        openedPatientFromQueue = true;
        if (patientBackToQueueBtn) patientBackToQueueBtn.hidden = false;
        switchTab("patients");
        await selectPatient(pid);
      }
      return;
    }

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
      const updated = await api.patch(`/api/v1/queue/${encodeURIComponent(id)}/${action}`);
      if (action === "check-in") {
        const tokenText = updated?.queueNumber != null ? ` Token #${updated.queueNumber} assigned.` : "";
        notify(`Patient checked in.${tokenText}`, "success");
      } else {
        notify(`Queue entry skipped.`, "success");
      }
      await loadQueue();
    } catch (err) {
      notify(err?.message || "Action failed.", "error");
      btn.disabled = false;
    }
  }

  queueTbody.addEventListener("click", handleQueueTableClick);
  if (reservedTbody) {
    reservedTbody.addEventListener("click", handleQueueTableClick);
  }

  cancelModalClose.addEventListener("click", () => {
    cancelModal.hidden = true;
    pendingCancelId = null;
  });

  document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape") return;
    if (staffConfirmModal && !staffConfirmModal.hidden) {
      closeStaffConfirm(false);
    } else if (dispenseModal && !dispenseModal.hidden) {
      dispenseModal.hidden = true;
    } else if (!cancelModal.hidden) {
      cancelModal.hidden = true;
      pendingCancelId = null;
    }
  });

  function askStaffConfirm({ title, message, confirmLabel = "Confirm" }) {
    staffConfirmTitle.textContent = title;
    staffConfirmMessage.textContent = message;
    staffConfirmOk.textContent = confirmLabel;
    staffConfirmModal.hidden = false;
    staffConfirmOk.focus();
    return new Promise((resolve) => {
      staffConfirmResolver = resolve;
    });
  }

  function closeStaffConfirm(result) {
    staffConfirmModal.hidden = true;
    if (staffConfirmResolver) {
      const fn = staffConfirmResolver;
      staffConfirmResolver = null;
      fn(result);
    }
  }

  if (staffConfirmCancel) staffConfirmCancel.addEventListener("click", () => closeStaffConfirm(false));
  if (staffConfirmOk) staffConfirmOk.addEventListener("click", () => closeStaffConfirm(true));
  if (dispenseModalClose) {
    dispenseModalClose.addEventListener("click", () => {
      dispenseModal.hidden = true;
    });
  }

  async function loadStaffStockItems() {
    try {
      const items = await api.get("/api/v1/stock/items");
      staffStockItems = Array.isArray(items) ? items : [];
    } catch {
      staffStockItems = [];
    }
  }

  async function refreshStaffDispenseModalOnStockUpdate() {
    await loadStaffStockItems();
    if (dispenseModal && !dispenseModal.hidden && activeDispenseQueueEntryId) {
      await fetchAndRenderStaffPrescription();
    }
  }

  async function openStaffDispenseModal(queueEntryId) {
    activeDispenseQueueEntryId = queueEntryId;
    activeStaffPrescription = null;
    openHistoryItemIds.clear();
    showAlert(dispenseModalError, "");
    showAlert(dispenseModalInfo, "");
    dispenseModalSubtitle.textContent = "Loading finalized prescription...";
    dispenseModalStatus.hidden = true;
    dispenseItemsList.innerHTML = "";
    if (ui) {
      ui.renderLoading(dispenseModalState, "Loading prescription for dispensing...");
    } else {
      dispenseModalState.textContent = "Loading prescription...";
      dispenseModalState.hidden = false;
    }
    dispenseModal.hidden = false;
    await loadStaffStockItems();
    await fetchAndRenderStaffPrescription();
  }

  async function fetchAndRenderStaffPrescription() {
    if (!activeDispenseQueueEntryId) return;
    try {
      const rx = await api.get(`/api/v1/staff/prescriptions/queue-entry/${encodeURIComponent(activeDispenseQueueEntryId)}`);
      activeStaffPrescription = rx;
      dispenseModalSubtitle.textContent = `Patient: ${rx.patientName || "—"}`;
      dispenseModalStatus.textContent = rx.status || "—";
      dispenseModalStatus.className = `status-pill ${statusPillClass(rx.status)}`;
      dispenseModalStatus.hidden = false;

      const items = Array.isArray(rx.items) ? rx.items : [];
      if (items.length === 0) {
        if (ui) {
          ui.renderEmpty(dispenseModalState, "No medicines in this prescription.");
        } else {
          dispenseModalState.textContent = "No medicines in this prescription.";
          dispenseModalState.hidden = false;
        }
        dispenseItemsList.innerHTML = "";
        return;
      }

      const availableStockOptions = staffStockItems
        .filter((s) => !s.expired && Number(s.quantityOnHand) > 0)
        .map(
          (s) =>
            `<option value="${api.escapeHtml(s.id)}">${api.escapeHtml(s.name)} (${api.escapeHtml(s.quantityOnHand)} ${api.escapeHtml(s.unit)})</option>`
        )
        .join("");

      dispenseModalState.hidden = true;
      dispenseItemsList.innerHTML = items
        .map((item) => {
          const prescribed = Number(item.quantity ?? 0);
          const dispensed = Number(item.dispensedQuantity ?? 0);
          const pending = item.pendingQuantity != null ? Number(item.pendingQuantity) : Math.max(0, prescribed - dispensed);
          const isClosed = Boolean(item.dispensingClosed);
          const isStockLinked = Boolean(item.stockItemId);
          const linkedStock = isStockLinked ? staffStockItems.find((s) => s.id === item.stockItemId) : null;
          const hasLinkedStockAvail = isStockLinked
            ? (linkedStock ? (!linkedStock.expired && Number(linkedStock.quantityOnHand) > 0) : true)
            : availableStockOptions.length > 0;
          const canShowDispense = !isClosed && pending > 0 && hasLinkedStockAvail;
          const historyOpen = openHistoryItemIds.has(item.id);

          let closedLabel = "Open";
          let closedClass = "status-waiting";
          if (isClosed) {
            if (dispensed === 0) {
              closedLabel = "Closed — Not Dispensed";
              closedClass = "status-neutral";
            } else if (pending > 0) {
              closedLabel = "Closed — Partially Dispensed";
              closedClass = "status-skipped";
            } else {
              closedLabel = "Closed — Dispensed";
              closedClass = "status-completed";
            }
          }

          return `
            <div class="subpanel" data-dispense-item-card="${api.escapeHtml(item.id)}">
              <div class="panel-header" style="margin-bottom: 0.45rem;">
                <div>
                  <strong>${api.escapeHtml(item.medicineName)}</strong>
                  <span class="status-pill ${closedClass}" style="margin-left: 0.4rem;">
                    ${api.escapeHtml(closedLabel)}
                  </span>
                </div>
                <button type="button" class="btn btn-secondary btn-xs" data-dispense-history="${api.escapeHtml(item.id)}">
                  ${historyOpen ? "Hide History" : "History"}
                </button>
              </div>
              <div class="slot-meta" style="margin-bottom: 0.55rem;">
                ${api.escapeHtml(item.dosage)} · ${api.escapeHtml(item.frequency)}
                ${item.durationDays ? ` · ${api.escapeHtml(item.durationDays)} days` : ""}
                ${item.instructions ? ` · ${api.escapeHtml(item.instructions)}` : ""}
              </div>
              <div class="kv-list" style="margin-bottom: 0.65rem;">
                <div class="kv-row">
                  <span>Prescribed: <strong>${api.escapeHtml(prescribed)}</strong> · Dispensed: <strong>${api.escapeHtml(dispensed)}</strong></span>
                  <span>Pending: <strong class="${pending > 0 ? "" : "slot-meta"}">${api.escapeHtml(pending)}</strong></span>
                </div>
              </div>
              ${
                !isClosed
                  ? `<div style="display: grid; gap: 0.5rem;">
                      ${
                        canShowDispense
                          ? `<div class="table-actions" style="align-items: center; flex-wrap: wrap;">
                              ${
                                !isStockLinked
                                  ? `<select id="disp-stock-${api.escapeHtml(item.id)}" aria-label="Select stock item" style="max-width: 240px; padding: 0.35rem 0.5rem; border: 1px solid var(--border); border-radius: 6px; background: var(--surface); color: var(--text);">
                                      <option value="">-- Select stock item --</option>
                                      ${availableStockOptions}
                                    </select>`
                                  : ""
                              }
                              <label for="disp-qty-${api.escapeHtml(item.id)}" class="slot-meta">Qty:</label>
                              <input type="number" id="disp-qty-${api.escapeHtml(item.id)}" min="1" max="${api.escapeHtml(pending)}" value="${api.escapeHtml(pending)}" style="width: 84px; padding: 0.35rem 0.5rem; border: 1px solid var(--border); border-radius: 6px; background: var(--surface); color: var(--text);" />
                              <button type="button" class="btn btn-primary btn-xs" data-dispense-submit="${api.escapeHtml(item.id)}" data-max-pending="${api.escapeHtml(pending)}" data-stock-linked="${isStockLinked ? "true" : "false"}">Dispense</button>
                            </div>`
                          : `<div class="slot-meta">No available stock for dispensing. You may close this line as Not Dispensed.</div>`
                      }
                      <div>
                        <button type="button" class="btn btn-secondary btn-xs" data-close-undispensed="${api.escapeHtml(item.id)}">Close as Not Dispensed</button>
                      </div>
                    </div>`
                  : `<div class="slot-meta">Line closed. Remaining pending quantity (${api.escapeHtml(pending)}) cannot be dispensed.</div>`
              }
              <div id="disp-history-${api.escapeHtml(item.id)}" style="margin-top: 0.75rem;" ${historyOpen ? "" : "hidden"}></div>
            </div>`;
        })
        .join("");

      for (const itemId of openHistoryItemIds) {
        await loadDispensingHistory(itemId);
      }
    } catch (err) {
      dispenseItemsList.innerHTML = "";
      const msg = err?.status === 409
        ? (err?.message || "Prescription is only available after consultation is completed and prescription is finalized.")
        : (err?.message || "No finalized prescription available for this queue entry.");
      if (ui) {
        ui.renderEmpty(dispenseModalState, msg);
      } else {
        dispenseModalState.textContent = msg;
        dispenseModalState.hidden = false;
      }
    }
  }

  async function loadDispensingHistory(itemId) {
    if (!activeStaffPrescription) return;
    const container = document.getElementById(`disp-history-${itemId}`);
    if (!container) return;
    container.hidden = false;
    container.innerHTML = `<div class="slot-meta">Loading dispensing history...</div>`;

    try {
      const records = await api.get(
        `/api/v1/staff/prescriptions/${encodeURIComponent(activeStaffPrescription.id)}/items/${encodeURIComponent(itemId)}/dispensing`
      );
      const list = Array.isArray(records) ? records : [];
      if (list.length === 0) {
        container.innerHTML = `<div class="slot-meta">No dispensing records yet.</div>`;
        return;
      }

      const reversedOriginalIds = new Set(
        list.filter((r) => r.originalDispensingId).map((r) => r.originalDispensingId)
      );

      container.innerHTML = `
        <div class="kv-list" style="border-top: 1px solid var(--border); padding-top: 0.55rem;">
          ${list
            .map((r) => {
              const isDispense = r.action === "DISPENSE";
              const isAlreadyReversed = isDispense && reversedOriginalIds.has(r.id);
              const canReverse = isDispense && !isAlreadyReversed;
              return `
                <div class="kv-row" style="align-items: center;">
                  <div>
                    <span class="status-pill ${isDispense ? "status-completed" : "status-cancelled"}">${api.escapeHtml(r.action)}</span>
                    <strong style="margin-left: 0.4rem;">Qty ${api.escapeHtml(r.quantity)}</strong>
                    ${isAlreadyReversed ? `<span class="slot-meta" style="margin-left: 0.35rem;">(Reversed)</span>` : ""}
                    <div class="slot-meta">${api.escapeHtml(api.formatDateTimeIST(r.createdAt))}</div>
                  </div>
                  ${
                    canReverse
                      ? `<button type="button" class="btn btn-danger btn-xs" data-reverse-dispense="${api.escapeHtml(r.id)}" data-item-id="${api.escapeHtml(itemId)}">Reverse</button>`
                      : ""
                  }
                </div>`;
            })
            .join("")}
        </div>`;
    } catch (err) {
      container.innerHTML = `<div class="alert alert-error">${api.escapeHtml(err?.message || "Failed to load dispensing history.")}</div>`;
    }
  }

  if (dispenseItemsList) {
    dispenseItemsList.addEventListener("click", async (event) => {
      const histBtn = event.target.closest("button[data-dispense-history]");
      if (histBtn) {
        const itemId = histBtn.dataset.dispenseHistory;
        if (openHistoryItemIds.has(itemId)) {
          openHistoryItemIds.delete(itemId);
          const container = document.getElementById(`disp-history-${itemId}`);
          if (container) container.hidden = true;
          histBtn.textContent = "History";
        } else {
          openHistoryItemIds.add(itemId);
          histBtn.textContent = "Hide History";
          await loadDispensingHistory(itemId);
        }
        return;
      }

      const dispenseBtn = event.target.closest("button[data-dispense-submit]");
      if (dispenseBtn) {
        if (dispenseInFlight || !activeStaffPrescription) return;
        const itemId = dispenseBtn.dataset.dispenseSubmit;
        const maxPending = Number(dispenseBtn.dataset.maxPending || 0);
        const isStockLinked = dispenseBtn.dataset.stockLinked === "true";
        const stockSelect = document.getElementById(`disp-stock-${itemId}`);
        const selectedStockId = stockSelect ? stockSelect.value : "";
        const qtyInput = document.getElementById(`disp-qty-${itemId}`);
        const quantity = Number(qtyInput?.value || 0);
        showAlert(dispenseModalError, "");
        showAlert(dispenseModalInfo, "");

        if (!isStockLinked && !selectedStockId) {
          showAlert(dispenseModalError, "Select a stock item to dispense from, or click Close as Not Dispensed.");
          return;
        }
        if (!Number.isInteger(quantity) || quantity < 1) {
          showAlert(dispenseModalError, "Enter a valid positive integer quantity.");
          return;
        }
        if (maxPending > 0 && quantity > maxPending) {
          showAlert(dispenseModalError, `Quantity cannot exceed pending quantity (${maxPending}).`);
          return;
        }

        const confirmed = await askStaffConfirm({
          title: "Confirm Prescription Dispense",
          message: `Dispense ${quantity} unit(s)? This will permanently close this prescription line (any unfulfilled remainder cannot be dispensed later).`,
          confirmLabel: "Confirm Dispense",
        });
        if (!confirmed) return;

        dispenseInFlight = true;
        dispenseBtn.disabled = true;
        try {
          const payload = isStockLinked ? { quantity } : { quantity, stockItemId: selectedStockId };
          const res = await api.post(
            `/api/v1/staff/prescriptions/${encodeURIComponent(activeStaffPrescription.id)}/items/${encodeURIComponent(itemId)}/dispense`,
            payload
          );
          const stockMsg = res?.stockQuantityAfter != null ? ` Stock remaining: ${res.stockQuantityAfter}.` : "";
          showAlert(dispenseModalInfo, `Dispensed ${res?.dispensedNow ?? quantity}.${stockMsg}`, "success");
          notify("Prescription quantity dispensed.", "success");
          await loadStaffStockItems();
          await fetchAndRenderStaffPrescription();
        } catch (err) {
          showAlert(dispenseModalError, err?.message || "Dispensing failed.");
          dispenseBtn.disabled = false;
        } finally {
          dispenseInFlight = false;
        }
        return;
      }

      const closeUndispensedBtn = event.target.closest("button[data-close-undispensed]");
      if (closeUndispensedBtn) {
        if (dispenseInFlight || !activeStaffPrescription) return;
        const itemId = closeUndispensedBtn.dataset.closeUndispensed;
        const confirmed = await askStaffConfirm({
          title: "Close as Not Dispensed",
          message: "Close this prescription item as Not Dispensed? The remaining quantity will become permanently unfulfillable.",
          confirmLabel: "Close Item",
        });
        if (!confirmed) return;

        showAlert(dispenseModalError, "");
        showAlert(dispenseModalInfo, "");
        dispenseInFlight = true;
        closeUndispensedBtn.disabled = true;
        try {
          await api.post(
            `/api/v1/staff/prescriptions/${encodeURIComponent(activeStaffPrescription.id)}/items/${encodeURIComponent(itemId)}/close-undispensed`
          );
          showAlert(dispenseModalInfo, "Prescription item closed as Not Dispensed.", "success");
          notify("Prescription item closed.", "success");
          await fetchAndRenderStaffPrescription();
        } catch (err) {
          showAlert(dispenseModalError, err?.message || "Could not close prescription item.");
          closeUndispensedBtn.disabled = false;
        } finally {
          dispenseInFlight = false;
        }
        return;
      }

      const reverseBtn = event.target.closest("button[data-reverse-dispense]");
      if (reverseBtn) {
        if (dispenseInFlight || !activeStaffPrescription) return;
        const dispensingId = reverseBtn.dataset.reverseDispense;
        const itemId = reverseBtn.dataset.itemId;
        const confirmed = await askStaffConfirm({
          title: "Reverse Dispense Record",
          message: "Reverse this dispense record? This will restore stock and reduce the dispensed quantity.",
          confirmLabel: "Reverse Dispense",
        });
        if (!confirmed) return;

        showAlert(dispenseModalError, "");
        showAlert(dispenseModalInfo, "");
        dispenseInFlight = true;
        reverseBtn.disabled = true;
        try {
          const res = await api.post(
            `/api/v1/staff/prescriptions/${encodeURIComponent(activeStaffPrescription.id)}/items/${encodeURIComponent(itemId)}/dispensing/${encodeURIComponent(dispensingId)}/reverse`
          );
          const stockMsg = res?.stockQuantityAfter != null ? ` Stock restored to: ${res.stockQuantityAfter}.` : "";
          showAlert(dispenseModalInfo, `Dispensing reversed.${stockMsg}`, "success");
          notify("Dispensing reversed.", "success");
          await fetchAndRenderStaffPrescription();
        } catch (err) {
          showAlert(dispenseModalError, err?.message || "Could not reverse dispensing record.");
          reverseBtn.disabled = false;
        } finally {
          dispenseInFlight = false;
        }
      }
    });
  }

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
      notify("Queue entry cancelled.", "success");
      await loadQueue();
    } catch (err) {
      showAlert(cancelModalError, err?.message || "Could not cancel queue entry.");
    } finally {
      cancelModalConfirm.disabled = false;
    }
  });

  if (queueQuickChips) {
    queueQuickChips.addEventListener("click", (event) => {
      const chip = event.target.closest("button[data-queue-chip]");
      if (!chip) return;
      const val = chip.dataset.queueChip || "";
      queueStatusFilter.value = val;
      syncQueueChips(val);
      loadQueue();
    });
  }

  queueStatusFilter.addEventListener("change", () => {
    syncQueueChips(queueStatusFilter.value);
    loadQueue();
  });
  [queueDateInput, queueSourceFilter].forEach((el) =>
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
  walkinPatientSearch.addEventListener("keydown", (event) => {
    if (event.key === "Enter") {
      event.preventDefault();
      searchWalkInPatients();
    }
  });

  if (walkinGotoQueueBtn) {
    walkinGotoQueueBtn.addEventListener("click", () => switchTab("queue"));
  }

  walkinSearchResults.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-walkin-patient]");
    if (!btn || walkInSubmitting) return;
    walkInSubmitting = true;
    btn.disabled = true;
    showAlert(walkinError, "");
    try {
      const res = await api.post("/api/v1/walk-ins", { patientId: btn.dataset.walkinPatient });
      showWalkInConfirmation(res);
      notify(`Walk-in registered (#${res.queueNumber}).`, "success");
      loadQueue({ silent: true });
    } catch (err) {
      showAlert(walkinError, err?.message || "Walk-in registration failed.");
    } finally {
      walkInSubmitting = false;
      btn.disabled = false;
    }
  });

  walkinNewForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (walkInSubmitting) return;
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

    walkInSubmitting = true;
    walkinNewSubmit.disabled = true;
    try {
      const res = await api.post("/api/v1/walk-ins", payload);
      showWalkInConfirmation(res);
      walkinNewForm.reset();
      notify(`Walk-in registered (#${res.queueNumber}).`, "success");
      loadQueue({ silent: true });
    } catch (err) {
      showAlert(walkinError, err?.message || "Walk-in registration failed.");
    } finally {
      walkInSubmitting = false;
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
    if (ui) {
      ui.renderLoading(patientsState, "Loading patients...");
    } else {
      patientsState.textContent = "Loading patients...";
      patientsState.hidden = false;
    }
    patientsTableWrap.hidden = true;
    if (patientsPagination) patientsPagination.hidden = true;

    const q = patientSearchInput.value.trim();
    const params = new URLSearchParams({ page: String(patientPage), size: "20" });
    if (q) params.set("search", q);

    try {
      const page = await api.get(`/api/v1/patients?${params.toString()}`);
      const list = Array.isArray(page?.content) ? page.content : [];
      patientTotalPages = Math.max(1, Number(page?.totalPages || 1));
      if (list.length === 0) {
        if (ui) {
          ui.renderEmpty(patientsState, "No patients found.", "Try a different search or create a new patient.");
        } else {
          patientsState.textContent = "No patients found.";
        }
        return;
      }
      patientsTbody.innerHTML = list
        .map(
          (p) => `
          <tr class="${selectedPatientId === p.id ? "row-selected" : ""}">
            <td>${api.escapeHtml(p.fullName)}</td>
            <td class="mono">${api.escapeHtml(p.phone)}</td>
            <td><span class="status-pill ${p.active ? "status-active" : "status-inactive"}">${p.active ? "Active" : "Inactive"}</span></td>
            <td><button type="button" class="btn btn-secondary btn-xs" data-select-patient="${api.escapeHtml(p.id)}">View</button></td>
          </tr>`
        )
        .join("");
      patientsState.hidden = true;
      patientsTableWrap.hidden = false;
      if (patientsPagination) {
        patientsPageInfo.textContent = `Page ${patientPage + 1} of ${patientTotalPages} (${page?.totalElements ?? list.length} total)`;
        patientsPrevBtn.disabled = patientPage <= 0;
        patientsNextBtn.disabled = patientPage >= patientTotalPages - 1;
        patientsPagination.hidden = patientTotalPages <= 1;
      }
    } catch (err) {
      if (ui) {
        ui.renderError(patientsState, err?.message || "Failed to load patients.");
      } else {
        patientsState.textContent = err?.message || "Failed to load patients.";
      }
    }
  }

  patientSearchBtn.addEventListener("click", () => {
    patientPage = 0;
    loadPatients();
  });
  patientSearchInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      patientPage = 0;
      loadPatients();
    }
  });
  if (patientsPrevBtn) {
    patientsPrevBtn.addEventListener("click", () => {
      if (patientPage > 0) {
        patientPage -= 1;
        loadPatients();
      }
    });
  }
  if (patientsNextBtn) {
    patientsNextBtn.addEventListener("click", () => {
      if (patientPage < patientTotalPages - 1) {
        patientPage += 1;
        loadPatients();
      }
    });
  }
  if (patientBackToQueueBtn) {
    patientBackToQueueBtn.addEventListener("click", () => {
      openedPatientFromQueue = false;
      patientBackToQueueBtn.hidden = true;
      switchTab("queue");
    });
  }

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
      notify("Consent record saved.", "success");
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
      notify("Patient updated.", "success");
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
