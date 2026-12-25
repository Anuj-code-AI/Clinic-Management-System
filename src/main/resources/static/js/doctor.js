(() => {
  const api = window.ClinicApi;
  const auth = window.ClinicAuth;
  const ui = window.ClinicPortalUI;

  const EXPECTED_ROLE = "DOCTOR";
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
  const doctorTodayLabel = document.getElementById("doctor-today-label");

  // KPIs
  const kpiWaiting = document.getElementById("kpi-waiting");
  const kpiInConsult = document.getElementById("kpi-in-consult");
  const kpiCompleted = document.getElementById("kpi-completed");
  const kpiLastToken = document.getElementById("kpi-last-token");

  const navBtns = Array.from(document.querySelectorAll(".sidebar-nav-btn[data-tab]"));
  const tabPanels = {
    queue: document.getElementById("tab-queue"),
    patients: document.getElementById("tab-patients"),
    availability: document.getElementById("tab-availability"),
    stock: document.getElementById("tab-stock"),
  };

  let stockController = null;

  // Queue Strip & Spotlight
  const queueDateInput = document.getElementById("queue-date");
  const queueStatusFilter = document.getElementById("queue-status-filter");
  const queueSourceFilter = document.getElementById("queue-source-filter");
  const queueSearchInput = document.getElementById("queue-search");
  const queueRefreshBtn = document.getElementById("queue-refresh-btn");
  const queueLastUpdated = document.getElementById("queue-last-updated");
  const queueState = document.getElementById("queue-state");
  const queueStripWrap = document.getElementById("queue-strip-wrap");
  const queueStrip = document.getElementById("queue-strip");
  const reservedStripWrap = document.getElementById("reserved-strip-wrap");
  const reservedStrip = document.getElementById("reserved-strip");
  const reservedStripCount = document.getElementById("reserved-strip-count");

  const spotlightEmpty = document.getElementById("spotlight-empty");
  const spotlightCard = document.getElementById("spotlight-card");
  const spotlightToken = document.getElementById("spotlight-token");
  const spotlightName = document.getElementById("spotlight-name");
  const spotlightMeta = document.getElementById("spotlight-meta");
  const spotlightStatus = document.getElementById("spotlight-status");
  const spotlightActiveNotice = document.getElementById("spotlight-active-notice");
  const spotlightActiveText = document.getElementById("spotlight-active-text");
  const spotlightJumpActiveBtn = document.getElementById("spotlight-jump-active-btn");
  const spotlightPrevBtn = document.getElementById("spotlight-prev-btn");
  const spotlightNextBtn = document.getElementById("spotlight-next-btn");
  const spotlightCtaGroup = document.getElementById("spotlight-cta-group");

  const snapshotEmpty = document.getElementById("snapshot-empty");
  const snapshotPane = document.getElementById("snapshot-pane");
  const consultWaitingNotice = document.getElementById("consult-waiting-notice");
  const rxiNameInput = document.getElementById("rxi-name");
  const rxiStockHint = document.getElementById("rxi-stock-hint");
  const medSuggestions = document.getElementById("med-suggestions");

  // Cancel modal
  const cancelModal = document.getElementById("cancel-modal");
  const cancelReasonInput = document.getElementById("cancel-reason-input");
  const cancelModalError = document.getElementById("cancel-modal-error");
  const cancelModalClose = document.getElementById("cancel-modal-close");
  const cancelModalConfirm = document.getElementById("cancel-modal-confirm");

  // Confirm modal
  const confirmModal = document.getElementById("confirm-modal");
  const confirmModalTitle = document.getElementById("confirm-modal-title");
  const confirmModalMessage = document.getElementById("confirm-modal-message");
  const confirmModalCancel = document.getElementById("confirm-modal-cancel");
  const confirmModalOk = document.getElementById("confirm-modal-ok");

  // Read-only Rx Modal
  const rxHistoryModal = document.getElementById("rx-history-modal");
  const rxModalTitle = document.getElementById("rx-modal-title");
  const rxModalSubtitle = document.getElementById("rx-modal-subtitle");
  const rxModalStatus = document.getElementById("rx-modal-status");
  const rxModalBody = document.getElementById("rx-modal-body");
  const rxModalClose = document.getElementById("rx-modal-close");

  // Consultation & Prescription
  const consultQueueBadge = document.getElementById("consult-queue-badge");
  const consultEmpty = document.getElementById("consult-empty");
  const consultPane = document.getElementById("consult-pane");
  const consultError = document.getElementById("consult-error");
  const cGrantWaBtn = document.getElementById("c-grant-wa-btn");
  const cWithdrawWaBtn = document.getElementById("c-withdraw-wa-btn");
  const cOpenPatientBtn = document.getElementById("c-open-patient-btn");
  const cHistoryCount = document.getElementById("c-history-count");
  const cHistoryList = document.getElementById("c-history-list");

  const rxCreateForm = document.getElementById("rx-create-form");
  const rxCreateBtn = document.getElementById("rx-create-btn");
  const rxDetailPane = document.getElementById("rx-detail-pane");
  const rxStatusPill = document.getElementById("rx-status-pill");
  const rxEditMetaBtn = document.getElementById("rx-edit-meta-btn");
  const rxMetaView = document.getElementById("rx-meta-view");
  const rxEditMetaForm = document.getElementById("rx-edit-meta-form");
  const rxeSaveBtn = document.getElementById("rxe-save-btn");
  const rxeCancelBtn = document.getElementById("rxe-cancel-btn");
  const rxFinalizeBtn = document.getElementById("rx-finalize-btn");
  const rxVoidBtn = document.getElementById("rx-void-btn");
  const rxItemsList = document.getElementById("rx-items-list");
  const rxAddItemForm = document.getElementById("rx-add-item-form");
  const rxiAddBtn = document.getElementById("rxi-add-btn");
  const rxiStockLinkPill = document.getElementById("rxi-stock-link-pill");
  const rxiClearStockBtn = document.getElementById("rxi-clear-stock-btn");
  const rxDeliveryPane = document.getElementById("rx-delivery-pane");
  const rxSendWaBtn = document.getElementById("rx-send-wa-btn");
  const rxRefreshDeliveryBtn = document.getElementById("rx-refresh-delivery-btn");
  const rxDeliveryConsentNote = document.getElementById("rx-delivery-consent-note");
  const rxDeliveryStatus = document.getElementById("rx-delivery-status");

  // Patients tab
  const patientNewToggleBtn = document.getElementById("patient-new-toggle-btn");
  const patientCreateForm = document.getElementById("patient-create-form");
  const patientCreateError = document.getElementById("patient-create-error");
  const npSubmitBtn = document.getElementById("np-submit-btn");
  const npCancelBtn = document.getElementById("np-cancel-btn");

  const patientSearchInput = document.getElementById("patient-search-input");
  const patientActiveFilter = document.getElementById("patient-active-filter");
  const patientSearchBtn = document.getElementById("patient-search-btn");
  const patientsState = document.getElementById("patients-state");
  const patientsTableWrap = document.getElementById("patients-table-wrap");
  const patientsTbody = document.getElementById("patients-tbody");
  const patientsPagination = document.getElementById("patients-pagination");
  const patientsPageInfo = document.getElementById("patients-page-info");
  const patientsPrevBtn = document.getElementById("patients-prev-btn");
  const patientsNextBtn = document.getElementById("patients-next-btn");

  const patientRecordActions = document.getElementById("patient-record-actions");
  const patientEditToggleBtn = document.getElementById("patient-edit-toggle-btn");
  const patientDeactivateBtn = document.getElementById("patient-deactivate-btn");
  const patientDetailEmpty = document.getElementById("patient-detail-empty");
  const patientDetailWrap = document.getElementById("patient-detail-wrap");
  const patientDetailError = document.getElementById("patient-detail-error");
  const patientDetailPane = document.getElementById("patient-detail-pane");
  const patientEditForm = document.getElementById("patient-edit-form");
  const epSubmitBtn = document.getElementById("ep-submit-btn");
  const epCancelBtn = document.getElementById("ep-cancel-btn");

  const patientRxTotal = document.getElementById("patient-rx-total");
  const patientRxState = document.getElementById("patient-rx-state");
  const patientRxList = document.getElementById("patient-rx-list");
  const patientRxLoadMoreWrap = document.getElementById("patient-rx-load-more-wrap");
  const patientRxLoadMoreBtn = document.getElementById("patient-rx-load-more-btn");
  const patientConsentHistory = document.getElementById("patient-consent-history");

  // Availability tab
  const availRefreshBtn = document.getElementById("avail-refresh-btn");
  const availState = document.getElementById("avail-state");
  const availTableWrap = document.getElementById("avail-table-wrap");
  const availTbody = document.getElementById("avail-tbody");
  const availFormTitle = document.getElementById("avail-form-title");
  const avCancelEditBtn = document.getElementById("av-cancel-edit-btn");
  const availError = document.getElementById("avail-error");
  const availCreateForm = document.getElementById("avail-create-form");
  const avSubmitBtn = document.getElementById("av-submit-btn");

  let pollTimer = null;
  let sseClient = null;
  let activeTab = "queue";
  let pendingCancelId = null;
  let confirmResolver = null;

  let queueItems = [];
  let activeQueueEntry = null;
  let activePrescription = null;
  let activeWaConsentGranted = false;
  let stockCatalogue = [];
  let selectedStockItem = null;

  let patientPage = 0;
  let selectedPatient = null;
  let patientRxPage = 0;
  let patientRxHasNext = false;
  let editingAvailabilityId = null;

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
    if (s === "waiting" || s === "draft" || s === "pending") return "status-waiting";
    if (s === "in_consultation" || s === "queued" || s === "submitted" || s === "processing") return "status-in-progress";
    if (s === "completed" || s === "finalized" || s === "delivered" || s === "active" || s === "granted") return "status-completed";
    if (s === "cancelled" || s === "void" || s === "voided" || s === "failed" || s === "undelivered" || s === "inactive") return "status-cancelled";
    return "status-skipped";
  }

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

  function switchTab(tabName) {
    activeTab = tabName;
    navBtns.forEach((b) => b.classList.toggle("active", b.dataset.tab === tabName));
    Object.entries(tabPanels).forEach(([key, panel]) => {
      panel.hidden = key !== tabName;
    });
    if (tabName === "queue") loadQueue();
    if (tabName === "patients") loadPatients();
    if (tabName === "availability") loadAvailability();
    if (tabName === "stock" && stockController) stockController.refresh();
  }

  navBtns.forEach((btn) => {
    btn.addEventListener("click", () => switchTab(btn.dataset.tab));
  });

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
            loadStockCatalogue();
            if (activeTab === "patients") loadPatients();
            if (stockController) stockController.handleSseStockUpdated();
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
          if (type === "PRESCRIPTION_FINALIZED" || type === "PRESCRIPTION_VOIDED") {
            if (activeQueueEntry) {
              loadPrescriptionForQueueEntry(activeQueueEntry.id, activeQueueEntry.status);
              loadConsultationHistory(activeQueueEntry.patientId);
            }
            return;
          }
          if (type === "STOCK_UPDATED") {
            loadStockCatalogue();
            if (stockController) stockController.handleSseStockUpdated();
            return;
          }
          if (
            type === "PATIENT_CREATED" ||
            type === "PATIENT_UPDATED" ||
            type === "PATIENT_ACTIVATED" ||
            type === "PATIENT_DEACTIVATED"
          ) {
            if (activeTab === "patients") loadPatients();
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
    const name = user.username || "Doctor";
    navUserAvatar.textContent = name.charAt(0).toUpperCase();
    navUserName.textContent = name;
    navUserRole.textContent = user.role;

    const today = api.getTodayIST();
    doctorTodayLabel.textContent = api.formatDateOnly(today);
    queueDateInput.value = today;
    if (!stockController && window.ClinicStockUi && tabPanels.stock) {
      stockController = window.ClinicStockUi.mount(tabPanels.stock, {
        allowManualDispense: false,
        notify,
        onStockChanged: () => loadStockCatalogue(),
      });
    }
    loadStockCatalogue();
    loadQueue();
    startSse();
    startPolling();
  }

  async function loadStockCatalogue() {
    try {
      const items = await api.get("/api/v1/stock/items");
      stockCatalogue = Array.isArray(items) ? items : [];
    } catch {
      stockCatalogue = [];
    }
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

  document.addEventListener("visibilitychange", () => {
    if (!document.hidden && activeTab === "queue" && !dashboard.hidden) {
      loadQueue({ silent: true });
    }
  });

  // Queue + Counter
  async function loadQueueCounter(dateStr) {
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
      if (ui) {
        ui.renderLoading(queueState, "Loading queue...");
      } else {
        queueState.textContent = "Loading queue...";
        queueState.hidden = false;
      }
      queueStripWrap.hidden = true;
    }

    const selectedDate = queueDateInput.value || api.getTodayIST();
    const params = new URLSearchParams({ page: "0", size: "50", sort: "queueNumber,asc" });
    if (selectedDate) params.set("date", selectedDate);
    if (queueStatusFilter.value) params.set("status", queueStatusFilter.value);
    if (queueSourceFilter.value) params.set("source", queueSourceFilter.value);
    if (queueSearchInput.value.trim()) params.set("search", queueSearchInput.value.trim());

    loadQueueCounter(selectedDate);

    try {
      const pageData = await api.get(`/api/v1/queue?${params.toString()}`);
      const rawItems = Array.isArray(pageData?.content) ? pageData.content : [];
      const reservedItems = rawItems.filter((e) => e.status === "RESERVED");
      const activeItems = rawItems
        .filter((e) => e.status !== "RESERVED")
        .sort((a, b) => {
          const na = a.queueNumber != null ? Number(a.queueNumber) : Number.MAX_SAFE_INTEGER;
          const nb = b.queueNumber != null ? Number(b.queueNumber) : Number.MAX_SAFE_INTEGER;
          return na - nb;
        });
      const items = [...activeItems, ...reservedItems];
      queueItems = items;
      queueLastUpdated.textContent = `Updated ${api.formatDateTimeIST(new Date().toISOString())}`;

      // Update KPI counts from loaded queue
      kpiWaiting.textContent = String(items.filter((e) => e.status === "WAITING").length);
      kpiInConsult.textContent = String(items.filter((e) => e.status === "IN_CONSULTATION").length);
      kpiCompleted.textContent = String(items.filter((e) => e.status === "COMPLETED").length);

      if (items.length === 0) {
        if (ui) {
          ui.renderEmpty(queueState, "No queue entries match the current filters.", "Try clearing filters or selecting another date.");
        } else {
          queueState.textContent = "No queue entries match the current filters.";
          queueState.hidden = false;
        }
        queueStripWrap.hidden = true;
        if (reservedStripWrap) reservedStripWrap.hidden = true;
        renderSpotlight(null);
        return;
      }

      // Preserve current selection if still in list; otherwise pick active consultation or first active item
      let selected = activeQueueEntry ? items.find((e) => e.id === activeQueueEntry.id) : null;
      if (!selected && !activeQueueEntry) {
        selected = activeItems.find((e) => e.status === "IN_CONSULTATION") || activeItems.find((e) => e.status === "WAITING") || activeItems[0] || reservedItems[0];
        if (selected) {
          await selectQueueEntry(selected, { loadDetails: true });
        }
      } else if (selected) {
        activeQueueEntry = selected;
        renderSpotlight(selected);
      }

      renderQueueStrip(items);
      queueState.hidden = true;
      queueStripWrap.hidden = activeItems.length === 0;
      if (reservedStripWrap) reservedStripWrap.hidden = reservedItems.length === 0;
    } catch (err) {
      if (ui) {
        ui.renderError(queueState, err?.message || "Failed to load queue.");
      } else {
        queueState.textContent = err?.message || "Failed to load queue.";
        queueState.hidden = false;
      }
      queueStripWrap.hidden = true;
    }
  }

  function renderQueueChip(entry) {
    const isSelected = activeQueueEntry && activeQueueEntry.id === entry.id;
    const isReserved = entry.status === "RESERVED";
    const isActiveConsult = entry.status === "IN_CONSULTATION";
    const tokenLabel = entry.queueNumber != null ? `#${api.escapeHtml(entry.queueNumber)}` : "Not Arrived";
    const apptTime = entry.appointmentStartTime ? `Appt ${String(entry.appointmentStartTime).slice(0, 5)}` : "";
    const metaRight = entry.checkedInAt
      ? api.formatDateTimeIST(entry.checkedInAt)
      : (apptTime || "Not checked in");
    return `
      <button
        type="button"
        role="option"
        aria-selected="${isSelected ? "true" : "false"}"
        class="queue-chip-card ${isSelected ? "is-selected" : ""} ${isReserved ? "is-reserved" : ""} ${isActiveConsult ? "is-active-consult" : ""}"
        data-queue-select="${api.escapeHtml(entry.id)}"
      >
        <div class="queue-chip-top">
          <span class="queue-chip-token">${tokenLabel}</span>
          ${isActiveConsult ? `<span class="active-dot">Active</span>` : `<span class="status-pill ${statusPillClass(entry.status)}">${api.escapeHtml(entry.status)}</span>`}
        </div>
        <div class="queue-chip-name">${api.escapeHtml(entry.patientName)}</div>
        <div class="queue-chip-meta">
          <span>${api.escapeHtml(entry.source === "ONLINE_APPOINTMENT" ? "Online" : "Walk-In")}</span>
          <span>${api.escapeHtml(metaRight)}</span>
        </div>
      </button>`;
  }

  function renderQueueStrip(items) {
    const activeItems = items.filter((e) => e.status !== "RESERVED");
    const reservedItems = items.filter((e) => e.status === "RESERVED");
    queueStrip.innerHTML = activeItems.map(renderQueueChip).join("");
    if (reservedStrip) {
      reservedStrip.innerHTML = reservedItems.map(renderQueueChip).join("");
    }
    if (reservedStripCount) {
      reservedStripCount.textContent = String(reservedItems.length);
    }
  }

  function renderSpotlight(entry) {
    if (!entry) {
      spotlightEmpty.hidden = false;
      spotlightCard.hidden = true;
      return;
    }
    spotlightEmpty.hidden = true;
    spotlightCard.hidden = false;

    spotlightToken.textContent = entry.queueNumber != null ? `#${entry.queueNumber}` : "No Token";
    spotlightName.textContent = entry.patientName || "—";
    spotlightStatus.textContent = entry.status || "—";
    spotlightStatus.className = `status-pill ${statusPillClass(entry.status)}`;

    const arrivalText = entry.checkedInAt
      ? `Checked in ${api.formatDateTimeIST(entry.checkedInAt)}`
      : `Reserved ${api.formatDateTimeIST(entry.createdAt)}`;
    const apptPart = entry.appointmentStartTime
      ? `<span>·</span><span>Appt ${api.escapeHtml(String(entry.appointmentStartTime).slice(0, 5))}</span>`
      : "";
    spotlightMeta.innerHTML = `
      <span class="mono">${api.escapeHtml(entry.patientPhone || "—")}</span>
      <span>·</span>
      <span>${api.escapeHtml(entry.source === "ONLINE_APPOINTMENT" ? "Online Appointment" : "Walk-In")}</span>
      ${apptPart}
      <span>·</span>
      <span>${api.escapeHtml(arrivalText)}</span>
    `;

    // Show notice if another patient is currently IN_CONSULTATION
    const activeConsult = queueItems.find((e) => e.status === "IN_CONSULTATION");
    if (activeConsult && activeConsult.id !== entry.id) {
      spotlightActiveText.textContent = `Active consultation: #${activeConsult.queueNumber} ${activeConsult.patientName}. Navigating does not change queue status.`;
      spotlightActiveNotice.hidden = false;
      spotlightJumpActiveBtn.dataset.jumpId = activeConsult.id;
    } else {
      spotlightActiveNotice.hidden = true;
    }

    const idx = queueItems.findIndex((e) => e.id === entry.id);
    spotlightPrevBtn.disabled = idx <= 0;
    spotlightNextBtn.disabled = idx < 0 || idx >= queueItems.length - 1;

    const canCheckIn = entry.status === "RESERVED";
    const canStart = entry.status === "WAITING" || entry.status === "SKIPPED";
    const canComplete = entry.status === "IN_CONSULTATION";
    const canSkip = entry.status === "WAITING";
    const canCancel = entry.status === "RESERVED" || entry.status === "WAITING" || entry.status === "SKIPPED";

    spotlightCtaGroup.innerHTML = `
      ${canCheckIn ? `<button type="button" class="btn btn-secondary btn-xs" data-qaction="check-in" data-id="${api.escapeHtml(entry.id)}">Check In</button>` : ""}
      ${canStart ? `<button type="button" class="btn btn-primary btn-xs" data-qaction="start" data-id="${api.escapeHtml(entry.id)}">Start Consultation</button>` : ""}
      ${canComplete ? `<button type="button" class="btn btn-primary btn-xs" data-qaction="complete" data-id="${api.escapeHtml(entry.id)}">Complete Consultation</button>` : ""}
      ${canSkip ? `<button type="button" class="btn btn-secondary btn-xs" data-qaction="skip" data-id="${api.escapeHtml(entry.id)}">Skip</button>` : ""}
      ${canCancel ? `<button type="button" class="btn btn-danger btn-xs" data-qaction="cancel" data-id="${api.escapeHtml(entry.id)}">Cancel</button>` : ""}
    `;
  }

  async function selectQueueEntry(entry, { loadDetails = true } = {}) {
    if (!entry) return;
    activeQueueEntry = entry;
    renderQueueStrip(queueItems);
    renderSpotlight(entry);
    if (loadDetails) {
      await openConsultation(entry);
    }
  }

  async function handleQueueStripClick(event) {
    const card = event.target.closest("button[data-queue-select]");
    if (!card) return;
    const entry = queueItems.find((e) => e.id === card.dataset.queueSelect);
    if (entry) {
      await selectQueueEntry(entry, { loadDetails: true });
    }
  }

  queueStrip.addEventListener("click", handleQueueStripClick);
  if (reservedStrip) {
    reservedStrip.addEventListener("click", handleQueueStripClick);
  }

  queueStrip.addEventListener("keydown", async (event) => {
    if (event.key !== "ArrowRight" && event.key !== "ArrowLeft") return;
    if (!queueItems.length) return;
    event.preventDefault();
    const idx = activeQueueEntry ? queueItems.findIndex((e) => e.id === activeQueueEntry.id) : -1;
    const nextIdx = event.key === "ArrowRight"
      ? Math.min(queueItems.length - 1, idx + 1)
      : Math.max(0, idx <= 0 ? 0 : idx - 1);
    const target = queueItems[nextIdx];
    if (target) {
      await selectQueueEntry(target, { loadDetails: true });
      const btn = queueStrip.querySelector(`button[data-queue-select="${CSS.escape(target.id)}"]`);
      if (btn) btn.scrollIntoView({ behavior: "smooth", inline: "nearest", block: "nearest" });
    }
  });

  spotlightPrevBtn.addEventListener("click", async () => {
    const idx = activeQueueEntry ? queueItems.findIndex((e) => e.id === activeQueueEntry.id) : -1;
    if (idx > 0) {
      await selectQueueEntry(queueItems[idx - 1], { loadDetails: true });
    }
  });

  spotlightNextBtn.addEventListener("click", async () => {
    const idx = activeQueueEntry ? queueItems.findIndex((e) => e.id === activeQueueEntry.id) : -1;
    if (idx >= 0 && idx < queueItems.length - 1) {
      await selectQueueEntry(queueItems[idx + 1], { loadDetails: true });
    }
  });

  spotlightJumpActiveBtn.addEventListener("click", async () => {
    const target = queueItems.find((e) => e.id === spotlightJumpActiveBtn.dataset.jumpId);
    if (target) {
      await selectQueueEntry(target, { loadDetails: true });
    }
  });

  spotlightCtaGroup.addEventListener("click", async (event) => {
    const actionBtn = event.target.closest("button[data-qaction]");
    if (!actionBtn) return;

    const id = actionBtn.dataset.id;
    const action = actionBtn.dataset.qaction;

    if (action === "cancel") {
      pendingCancelId = id;
      cancelReasonInput.value = "";
      showAlert(cancelModalError, "");
      cancelModal.hidden = false;
      cancelReasonInput.focus();
      return;
    }

    actionBtn.disabled = true;
    try {
      const updated = await api.patch(`/api/v1/queue/${encodeURIComponent(id)}/${action}`);
      if (action === "check-in") {
        const tokenText = updated?.queueNumber != null ? ` Token #${updated.queueNumber} assigned.` : "";
        notify(`Patient checked in.${tokenText}`, "success");
      } else {
        notify(`Queue action '${action}' completed.`, "success");
      }
      await loadQueue();
      const refreshed = queueItems.find((e) => e.id === id) || updated;
      if (refreshed) {
        await selectQueueEntry(refreshed, { loadDetails: true });
      }
    } catch (err) {
      notify(err?.message || "Queue action failed.", "error");
      actionBtn.disabled = false;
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
      showAlert(cancelModalError, err?.message || "Cancel failed.");
    } finally {
      cancelModalConfirm.disabled = false;
    }
  });

  [queueDateInput, queueStatusFilter, queueSourceFilter].forEach((el) =>
    el.addEventListener("change", () => loadQueue())
  );
  queueSearchInput.addEventListener("input", () => loadQueue());
  queueRefreshBtn.addEventListener("click", () => loadQueue());

  // Consultation & Prescription
  async function openConsultation(entryOrId, patientIdArg, queueNumberArg = null) {
    const entry = typeof entryOrId === "object" && entryOrId !== null
      ? entryOrId
      : { id: entryOrId, patientId: patientIdArg, queueNumber: queueNumberArg, status: activeQueueEntry?.status };
    const queueEntryId = entry.id;
    const patientId = entry.patientId;
    const queueNumber = entry.queueNumber;

    activeQueueEntry = entry;
    consultEmpty.hidden = true;
    consultPane.hidden = false;
    if (snapshotEmpty) snapshotEmpty.hidden = true;
    if (snapshotPane) snapshotPane.hidden = false;
    if (queueNumber) {
      consultQueueBadge.textContent = `Token #${queueNumber}`;
      consultQueueBadge.hidden = false;
    } else {
      consultQueueBadge.hidden = true;
    }
    showAlert(consultError, "");

    try {
      const [patient, consents] = await Promise.all([
        api.get(`/api/v1/patients/${encodeURIComponent(patientId)}`),
        api.get(`/api/v1/patients/${encodeURIComponent(patientId)}/consents/current`),
      ]);

      document.getElementById("c-patient-name").textContent = patient.fullName || "—";
      document.getElementById("c-patient-phone").textContent = patient.phone || "—";
      document.getElementById("c-patient-meta").textContent = `${patient.dateOfBirth ? api.formatDateOnly(patient.dateOfBirth) : "DOB —"} · ${patient.gender || "Unspecified"}`;

      const waConsent = (Array.isArray(consents) ? consents : []).find(
        (c) => c.consentType === "WHATSAPP_PRESCRIPTION_DELIVERY"
      );
      activeWaConsentGranted = Boolean(waConsent && waConsent.granted);
      document.getElementById("c-wa-consent-badge").innerHTML = waConsent
        ? `<span class="status-pill ${waConsent.granted ? "status-granted" : "status-withdrawn"}">${waConsent.granted ? "GRANTED" : "WITHDRAWN"}</span>`
        : `<span class="status-pill status-neutral">NOT RECORDED</span>`;

      await Promise.all([
        loadConsultationHistory(patientId),
        loadPrescriptionForQueueEntry(queueEntryId, entry.status),
      ]);
    } catch (err) {
      showAlert(consultError, err?.message || "Failed to load consultation details.");
    }
  }

  async function loadConsultationHistory(patientId) {
    cHistoryCount.textContent = "";
    cHistoryList.innerHTML = `<div class="slot-meta">Loading prior prescriptions...</div>`;
    try {
      const page = await api.get(
        `/api/v1/patients/${encodeURIComponent(patientId)}/prescriptions?page=0&size=5&sort=prescribedAt,desc`
      );
      const list = Array.isArray(page?.content) ? page.content : [];
      cHistoryCount.textContent = `${page?.totalElements ?? list.length} total`;
      if (list.length === 0) {
        cHistoryList.innerHTML = `<div class="slot-meta">No prior prescriptions on file.</div>`;
        return;
      }
      cHistoryList.innerHTML = list.map((rx) => renderRxHistoryCard(rx, { compact: true })).join("");
    } catch (err) {
      cHistoryList.innerHTML = `<div class="slot-meta">${api.escapeHtml(err?.message || "Unable to load prior prescriptions.")}</div>`;
    }
  }

  function renderRxHistoryCard(rx, { compact = false } = {}) {
    const items = Array.isArray(rx.items) ? rx.items : [];
    const medsSummary =
      items.length > 0
        ? items.map((i) => `${i.medicineName} (${i.dosage})`).join(", ")
        : "No medicines recorded";

    return `
      <div class="rx-history-card">
        <div class="rx-history-head">
          <div>
            <strong>${api.escapeHtml(api.formatDateTimeIST(rx.prescribedAt))}</strong>
            <span class="rx-history-meta"> · Dr. ${api.escapeHtml(rx.doctorName || "—")}</span>
          </div>
          <div class="table-actions">
            <span class="status-pill ${statusPillClass(rx.status)}">${api.escapeHtml(rx.status)}</span>
            <button type="button" class="btn btn-secondary btn-xs" data-view-rx="${api.escapeHtml(rx.id)}">View Full Rx</button>
          </div>
        </div>
        <div class="rx-history-meta">
          <strong>Diagnosis:</strong> ${api.escapeHtml(rx.diagnosis || "—")}
          ${!compact && rx.followUpDate ? ` · <strong>Follow-up:</strong> ${api.escapeHtml(api.formatDateOnly(rx.followUpDate))}` : ""}
        </div>
        <div class="rx-meds-summary">${api.escapeHtml(medsSummary)}</div>
      </div>`;
  }

  async function openReadOnlyRxModal(prescriptionId) {
    rxModalTitle.textContent = "Prescription Details (Read-Only)";
    rxModalSubtitle.textContent = "Loading...";
    rxModalStatus.textContent = "—";
    rxModalStatus.className = "status-pill status-neutral";
    rxModalBody.innerHTML = `<div class="state-box">Loading prescription...</div>`;
    rxHistoryModal.hidden = false;

    try {
      const rx = await api.get(`/api/v1/prescriptions/${encodeURIComponent(prescriptionId)}`);
      rxModalSubtitle.textContent = `${rx.patientName || "Patient"} · Prescribed ${api.formatDateTimeIST(rx.prescribedAt)} by ${rx.doctorName || "Doctor"}`;
      rxModalStatus.textContent = rx.status;
      rxModalStatus.className = `status-pill ${statusPillClass(rx.status)}`;

      const items = Array.isArray(rx.items) ? rx.items : [];
      const itemsHtml =
        items.length === 0
          ? `<div class="state-box" style="padding: 0.75rem;">No medicines recorded.</div>`
          : `<div class="table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>Medicine</th>
                    <th>Dosage</th>
                    <th>Frequency</th>
                    <th>Duration</th>
                    <th>Qty</th>
                    <th>Instructions</th>
                  </tr>
                </thead>
                <tbody>
                  ${items
                    .map(
                      (i) => `
                    <tr>
                      <td><strong>${api.escapeHtml(i.medicineName)}</strong></td>
                      <td>${api.escapeHtml(i.dosage)}</td>
                      <td>${api.escapeHtml(i.frequency)}</td>
                      <td>${i.durationDays ? `${api.escapeHtml(i.durationDays)} days` : "—"}</td>
                      <td>${api.escapeHtml(i.quantity)}</td>
                      <td>${api.escapeHtml(i.instructions || "—")}</td>
                    </tr>`
                    )
                    .join("")}
                </tbody>
              </table>
            </div>`;

      rxModalBody.innerHTML = `
        <div class="kv-list" style="margin-bottom: 1rem;">
          <div class="kv-row"><span>Diagnosis</span><strong>${api.escapeHtml(rx.diagnosis || "—")}</strong></div>
          <div class="kv-row"><span>Notes / Advice</span><strong>${api.escapeHtml(rx.notes || "—")}</strong></div>
          <div class="kv-row"><span>Follow-up Date</span><strong>${rx.followUpDate ? api.escapeHtml(api.formatDateOnly(rx.followUpDate)) : "—"}</strong></div>
          <div class="kv-row"><span>Finalized At</span><strong>${rx.finalizedAt ? api.escapeHtml(api.formatDateTimeIST(rx.finalizedAt)) : "—"}</strong></div>
        </div>
        <h4 class="section-title-sm">Prescribed Medicines</h4>
        ${itemsHtml}
      `;
    } catch (err) {
      rxModalBody.innerHTML = `<div class="alert alert-error">${api.escapeHtml(err?.message || "Failed to load prescription.")}</div>`;
    }
  }

  rxModalClose.addEventListener("click", () => {
    rxHistoryModal.hidden = true;
  });

  document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape") return;
    if (!rxHistoryModal.hidden) {
      rxHistoryModal.hidden = true;
    } else if (!cancelModal.hidden) {
      cancelModal.hidden = true;
      pendingCancelId = null;
    } else if (!confirmModal.hidden) {
      closeConfirm(false);
    }
  });

  document.addEventListener("click", (event) => {
    const viewRxBtn = event.target.closest("button[data-view-rx]");
    if (viewRxBtn) {
      openReadOnlyRxModal(viewRxBtn.dataset.viewRx);
    }
  });

  cOpenPatientBtn.addEventListener("click", async () => {
    if (!activeQueueEntry) return;
    switchTab("patients");
    await openPatientRecord(activeQueueEntry.patientId);
  });

  async function recordWaConsent(granted) {
    if (!activeQueueEntry) return;
    try {
      await api.post(`/api/v1/patients/${encodeURIComponent(activeQueueEntry.patientId)}/consents`, {
        consentType: "WHATSAPP_PRESCRIPTION_DELIVERY",
        granted,
      });
      await openConsultation(activeQueueEntry);
      notify(`WhatsApp delivery consent ${granted ? "granted" : "withdrawn"}.`, "success");
    } catch (err) {
      showAlert(consultError, err?.message || "Could not update consent.");
    }
  }

  cGrantWaBtn.addEventListener("click", () => recordWaConsent(true));
  cWithdrawWaBtn.addEventListener("click", () => recordWaConsent(false));

  async function loadPrescriptionForQueueEntry(queueEntryId, queueStatus = null) {
    activePrescription = null;
    rxCreateForm.hidden = true;
    rxDetailPane.hidden = true;
    rxDeliveryPane.hidden = true;
    if (consultWaitingNotice) consultWaitingNotice.hidden = true;

    const canPrescribe = !queueStatus || queueStatus === "IN_CONSULTATION" || queueStatus === "COMPLETED";

    try {
      const rx = await api.get(`/api/v1/prescriptions/queue-entry/${encodeURIComponent(queueEntryId)}`);
      renderPrescription(rx);
    } catch (err) {
      if (err?.status === 404) {
        if (canPrescribe) {
          rxCreateForm.reset();
          rxCreateForm.hidden = false;
        } else if (consultWaitingNotice) {
          consultWaitingNotice.hidden = false;
        }
      } else {
        showAlert(consultError, err?.message || "Could not load prescription.");
      }
    }
  }

  function renderPrescription(rx) {
    activePrescription = rx;
    rxCreateForm.hidden = true;
    rxDetailPane.hidden = false;

    rxStatusPill.textContent = rx.status;
    rxStatusPill.className = `status-pill ${statusPillClass(rx.status)}`;

    document.getElementById("rx-view-diagnosis").textContent = rx.diagnosis || "—";
    document.getElementById("rx-view-notes").textContent = rx.notes || "—";
    document.getElementById("rx-view-followup").textContent = rx.followUpDate
      ? api.formatDateOnly(rx.followUpDate)
      : "—";

    const isDraft = rx.status === "DRAFT";
    const isFinalized = rx.status === "FINALIZED";

    if (rxEditMetaBtn) rxEditMetaBtn.hidden = !isDraft;
    if (rxEditMetaForm) rxEditMetaForm.hidden = true;
    if (rxMetaView) rxMetaView.hidden = false;
    rxFinalizeBtn.hidden = !isDraft;
    rxVoidBtn.hidden = !(isDraft || isFinalized);
    rxAddItemForm.hidden = !isDraft;

    const items = Array.isArray(rx.items) ? rx.items : [];
    if (items.length === 0) {
      rxItemsList.innerHTML = `<div class="state-box" style="padding: 0.75rem;">No medicines added yet.</div>`;
    } else {
      rxItemsList.innerHTML = items
        .map((item) => {
          const stockBadge = item.stockItemId
            ? `<span class="status-pill status-completed" style="font-size: 0.7rem;">Stock-Linked</span>`
            : `<span class="status-pill status-neutral" style="font-size: 0.7rem;">Manual</span>`;
          const dispenseInfo =
            item.dispensedQuantity != null || item.pendingQuantity != null
              ? ` · Dispensed ${api.escapeHtml(item.dispensedQuantity ?? 0)} / Pending ${api.escapeHtml(item.pendingQuantity ?? item.quantity)}`
              : "";
          return `
          <div class="kv-row" style="align-items: center;">
            <div>
              <div style="display: flex; align-items: center; gap: 0.45rem; flex-wrap: wrap;">
                <strong>${api.escapeHtml(item.medicineName)}</strong>
                ${stockBadge}
              </div>
              <div class="slot-meta">
                ${api.escapeHtml(item.dosage)} · ${api.escapeHtml(item.frequency)}
                ${item.durationDays ? ` · ${api.escapeHtml(item.durationDays)} days` : ""}
                · Qty ${api.escapeHtml(item.quantity)}${dispenseInfo}
                ${item.instructions ? ` · ${api.escapeHtml(item.instructions)}` : ""}
              </div>
            </div>
            ${isDraft ? `<button type="button" class="btn btn-danger btn-xs" data-remove-item="${api.escapeHtml(item.id)}">Remove</button>` : ""}
          </div>`;
        })
        .join("");
    }

    if (isFinalized) {
      rxDeliveryPane.hidden = false;
      if (activeWaConsentGranted) {
        rxSendWaBtn.hidden = false;
        rxDeliveryConsentNote.hidden = true;
      } else {
        rxSendWaBtn.hidden = true;
        rxDeliveryConsentNote.hidden = false;
        rxDeliveryConsentNote.textContent =
          "WhatsApp delivery requires granted WHATSAPP_PRESCRIPTION_DELIVERY consent from the patient.";
      }
      loadDeliveryStatus(rx.id);
    } else {
      rxDeliveryPane.hidden = true;
    }
  }

  async function loadDeliveryStatus(prescriptionId) {
    try {
      const ds = await api.get(`/api/v1/prescriptions/${encodeURIComponent(prescriptionId)}/delivery-status`);
      rxDeliveryStatus.innerHTML = `
        <div class="kv-row"><span>Delivery Status</span><span class="status-pill ${statusPillClass(ds.status)}">${api.escapeHtml(ds.status)}</span></div>
        <div class="kv-row"><span>Attempts</span><strong>${api.escapeHtml(ds.attemptCount)} / ${api.escapeHtml(ds.maxAttempts)}</strong></div>
        ${ds.lastError ? `<div class="kv-row"><span>Last Error</span><strong>${api.escapeHtml(ds.lastError)}</strong></div>` : ""}
        <div class="kv-row"><span>Updated</span><strong>${api.escapeHtml(api.formatDateTimeIST(ds.updatedAt))}</strong></div>
      `;
    } catch (err) {
      if (err?.status === 404) {
        rxDeliveryStatus.innerHTML = `<div class="slot-meta">Not queued for WhatsApp delivery yet.</div>`;
      } else {
        rxDeliveryStatus.innerHTML = `<div class="slot-meta">${api.escapeHtml(err?.message || "Unable to load delivery status.")}</div>`;
      }
    }
  }

  rxCreateForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!activeQueueEntry) return;
    showAlert(consultError, "");
    rxCreateBtn.disabled = true;
    try {
      const rx = await api.post("/api/v1/prescriptions", {
        queueEntryId: activeQueueEntry.id,
        diagnosis: document.getElementById("rx-diagnosis").value.trim() || null,
        notes: document.getElementById("rx-notes").value.trim() || null,
        followUpDate: document.getElementById("rx-followup").value || null,
      });
      renderPrescription(rx);
      showAlert(dashboardAlert, "Prescription draft created.", "success");
    } catch (err) {
      showAlert(consultError, err?.message || "Could not create prescription draft.");
    } finally {
      rxCreateBtn.disabled = false;
    }
  });

  // Edit Draft Metadata (PATCH /api/v1/prescriptions/{id})
  if (rxEditMetaBtn && rxEditMetaForm) {
    rxEditMetaBtn.addEventListener("click", () => {
      if (!activePrescription || activePrescription.status !== "DRAFT") return;
      document.getElementById("rxe-diagnosis").value = activePrescription.diagnosis || "";
      document.getElementById("rxe-notes").value = activePrescription.notes || "";
      document.getElementById("rxe-followup").value = activePrescription.followUpDate || "";
      if (rxMetaView) rxMetaView.hidden = true;
      rxEditMetaForm.hidden = false;
      document.getElementById("rxe-diagnosis").focus();
    });

    rxeCancelBtn.addEventListener("click", () => {
      rxEditMetaForm.hidden = true;
      if (rxMetaView) rxMetaView.hidden = false;
    });

    rxEditMetaForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      if (!activePrescription || activePrescription.status !== "DRAFT") return;
      showAlert(consultError, "");

      const diagVal = document.getElementById("rxe-diagnosis").value.trim();
      const notesVal = document.getElementById("rxe-notes").value.trim();
      const followVal = document.getElementById("rxe-followup").value;

      const payload = {
        diagnosis: diagVal || null,
        notes: notesVal || null,
        followUpDate: followVal || null,
      };

      rxeSaveBtn.disabled = true;
      try {
        const updated = await api.patch(`/api/v1/prescriptions/${encodeURIComponent(activePrescription.id)}`, payload);
        renderPrescription(updated);
        notify("Prescription draft updated.", "success");
      } catch (err) {
        showAlert(consultError, err?.message || "Could not update prescription draft.");
      } finally {
        rxeSaveBtn.disabled = false;
      }
    });
  }

  function clearSelectedStockItem() {
    selectedStockItem = null;
    if (rxiStockLinkPill) rxiStockLinkPill.hidden = true;
    if (rxiStockHint) rxiStockHint.textContent = "";
  }

  if (rxiClearStockBtn) {
    rxiClearStockBtn.addEventListener("click", clearSelectedStockItem);
  }

  rxAddItemForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!activePrescription) return;
    showAlert(consultError, "");

    const payload = {
      medicineName: document.getElementById("rxi-name").value.trim(),
      dosage: document.getElementById("rxi-dosage").value.trim(),
      frequency: document.getElementById("rxi-frequency").value.trim(),
      durationDays: document.getElementById("rxi-duration").value ? Number(document.getElementById("rxi-duration").value) : null,
      quantity: Number(document.getElementById("rxi-qty").value || 1),
      instructions: document.getElementById("rxi-instructions").value.trim() || null,
      sortOrder: (activePrescription.items || []).length,
      stockItemId: selectedStockItem ? selectedStockItem.id : null,
    };

    if (!payload.medicineName || !payload.dosage || !payload.frequency) {
      showAlert(consultError, "Medicine name, dosage, and frequency are required.");
      return;
    }

    rxiAddBtn.disabled = true;
    try {
      const updated = await api.post(`/api/v1/prescriptions/${encodeURIComponent(activePrescription.id)}/items`, payload);
      rxAddItemForm.reset();
      document.getElementById("rxi-qty").value = "1";
      clearSelectedStockItem();
      if (medSuggestions) medSuggestions.hidden = true;
      renderPrescription(updated);
      notify("Medicine added to prescription.", "success");
    } catch (err) {
      showAlert(consultError, err?.message || "Could not add medicine item.");
    } finally {
      rxiAddBtn.disabled = false;
    }
  });

  // Medicine stock autocomplete & quick-select presets
  function renderMedSuggestions(query) {
    if (!medSuggestions) return;
    const q = String(query || "").trim().toLowerCase();
    if (!q || stockCatalogue.length === 0) {
      medSuggestions.hidden = true;
      medSuggestions.innerHTML = "";
      return;
    }
    const matches = stockCatalogue
      .filter((item) => item.name && item.name.toLowerCase().includes(q))
      .slice(0, 8);
    if (matches.length === 0) {
      medSuggestions.hidden = true;
      medSuggestions.innerHTML = "";
      return;
    }
    medSuggestions.innerHTML = matches
      .map((item) => {
        const badge = item.expired
          ? `<span class="status-pill status-cancelled">Expired</span>`
          : item.lowStock
          ? `<span class="status-pill status-waiting">Low: ${api.escapeHtml(item.quantityOnHand)} ${api.escapeHtml(item.unit)}</span>`
          : `<span class="status-pill status-completed">In stock: ${api.escapeHtml(item.quantityOnHand)} ${api.escapeHtml(item.unit)}</span>`;
        return `
          <button type="button" class="med-suggestion-item" role="option" data-stock-id="${api.escapeHtml(item.id)}">
            <span><strong>${api.escapeHtml(item.name)}</strong> <span class="slot-meta">(${api.escapeHtml(item.unit)})</span></span>
            ${badge}
          </button>`;
      })
      .join("");
    medSuggestions.hidden = false;
  }

  if (rxiNameInput) {
    rxiNameInput.addEventListener("input", () => {
      if (selectedStockItem && rxiNameInput.value.trim() !== selectedStockItem.name) {
        clearSelectedStockItem();
      }
      renderMedSuggestions(rxiNameInput.value);
    });
    rxiNameInput.addEventListener("focus", () => {
      if (rxiNameInput.value.trim()) renderMedSuggestions(rxiNameInput.value);
    });
  }

  if (medSuggestions) {
    medSuggestions.addEventListener("click", (event) => {
      const btn = event.target.closest("button[data-stock-id]");
      if (!btn) return;
      const item = stockCatalogue.find((s) => s.id === btn.dataset.stockId);
      if (item && rxiNameInput) {
        selectedStockItem = item;
        rxiNameInput.value = item.name;
        if (rxiStockLinkPill) rxiStockLinkPill.hidden = false;
        if (rxiStockHint) {
          rxiStockHint.textContent = item.expired
            ? `Catalogue: Expired (${item.quantityOnHand} ${item.unit})`
            : `Catalogue: ${item.quantityOnHand} ${item.unit}${item.lowStock ? " (Low stock)" : ""}`;
        }
      }
      medSuggestions.hidden = true;
    });
  }

  document.addEventListener("click", (event) => {
    if (medSuggestions && !event.target.closest(".med-autocomplete-wrap")) {
      medSuggestions.hidden = true;
    }
    const presetBtn = event.target.closest("button[data-preset-val]");
    if (presetBtn) {
      const group = presetBtn.closest("[data-preset-target]");
      const targetId = group?.dataset.presetTarget;
      const input = targetId ? document.getElementById(targetId) : null;
      if (input) {
        input.value = presetBtn.dataset.presetVal || "";
        input.focus();
      }
    }
  });

  rxItemsList.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-remove-item]");
    if (!btn || !activePrescription) return;
    btn.disabled = true;
    try {
      const updated = await api.del(
        `/api/v1/prescriptions/${encodeURIComponent(activePrescription.id)}/items/${encodeURIComponent(btn.dataset.removeItem)}`
      );
      renderPrescription(updated);
    } catch (err) {
      showAlert(consultError, err?.message || "Could not remove item.");
      btn.disabled = false;
    }
  });

  rxFinalizeBtn.addEventListener("click", async () => {
    if (!activePrescription) return;
    const confirmed = await askConfirm({
      title: "Finalize Prescription",
      message: "Finalize this prescription? Medicines and notes will be locked for clinical record integrity.",
      confirmLabel: "Finalize Prescription",
    });
    if (!confirmed) return;

    rxFinalizeBtn.disabled = true;
    try {
      const updated = await api.patch(`/api/v1/prescriptions/${encodeURIComponent(activePrescription.id)}/finalize`);
      renderPrescription(updated);
      showAlert(dashboardAlert, "Prescription finalized.", "success");
    } catch (err) {
      showAlert(consultError, err?.message || "Could not finalize prescription.");
    } finally {
      rxFinalizeBtn.disabled = false;
    }
  });

  rxVoidBtn.addEventListener("click", async () => {
    if (!activePrescription) return;
    const confirmed = await askConfirm({
      title: "Void Prescription",
      message: "Void this prescription? This action cannot be undone.",
      confirmLabel: "Void Prescription",
      danger: true,
    });
    if (!confirmed) return;

    rxVoidBtn.disabled = true;
    try {
      const updated = await api.patch(`/api/v1/prescriptions/${encodeURIComponent(activePrescription.id)}/void`);
      renderPrescription(updated);
      showAlert(dashboardAlert, "Prescription voided.", "success");
    } catch (err) {
      showAlert(consultError, err?.message || "Could not void prescription.");
    } finally {
      rxVoidBtn.disabled = false;
    }
  });

  rxSendWaBtn.addEventListener("click", async () => {
    if (!activePrescription) return;
    rxSendWaBtn.disabled = true;
    try {
      await api.post(`/api/v1/prescriptions/${encodeURIComponent(activePrescription.id)}/send-whatsapp`);
      showAlert(dashboardAlert, "Prescription delivery queued. Check delivery status below.", "success");
      await loadDeliveryStatus(activePrescription.id);
    } catch (err) {
      showAlert(consultError, err?.message || "Could not queue WhatsApp delivery.");
    } finally {
      rxSendWaBtn.disabled = false;
    }
  });

  rxRefreshDeliveryBtn.addEventListener("click", () => {
    if (activePrescription) loadDeliveryStatus(activePrescription.id);
  });

  // Patients & Prescription History Tab
  patientNewToggleBtn.addEventListener("click", () => {
    patientCreateForm.hidden = !patientCreateForm.hidden;
    showAlert(patientCreateError, "");
  });

  npCancelBtn.addEventListener("click", () => {
    patientCreateForm.hidden = true;
    patientCreateForm.reset();
    showAlert(patientCreateError, "");
  });

  patientCreateForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    showAlert(patientCreateError, "");
    const payload = {
      fullName: document.getElementById("np-name").value.trim(),
      phone: document.getElementById("np-phone").value.trim(),
      email: document.getElementById("np-email").value.trim() || null,
      dateOfBirth: document.getElementById("np-dob").value || null,
      gender: document.getElementById("np-gender").value || null,
      address: document.getElementById("np-address").value.trim() || null,
    };
    if (!payload.fullName || !payload.phone) {
      showAlert(patientCreateError, "Full name and phone are required.");
      return;
    }
    npSubmitBtn.disabled = true;
    try {
      const created = await api.post("/api/v1/patients", payload);
      patientCreateForm.reset();
      patientCreateForm.hidden = true;
      showAlert(dashboardAlert, "Patient created.", "success");
      await loadPatients();
      await openPatientRecord(created.id);
    } catch (err) {
      showAlert(patientCreateError, err?.message || "Failed to create patient.");
    } finally {
      npSubmitBtn.disabled = false;
    }
  });

  async function loadPatients() {
    patientsState.textContent = "Loading patients...";
    patientsState.hidden = false;
    patientsTableWrap.hidden = true;
    patientsPagination.hidden = true;

    const q = patientSearchInput.value.trim();
    const params = new URLSearchParams({ page: String(patientPage), size: "20" });
    if (q) params.set("search", q);
    if (patientActiveFilter.value !== "") params.set("active", patientActiveFilter.value);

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
          <tr class="${selectedPatient && selectedPatient.id === p.id ? "row-selected" : ""}">
            <td>${api.escapeHtml(p.fullName)}</td>
            <td class="mono">${api.escapeHtml(p.phone)}</td>
            <td><span class="status-pill ${p.active ? "status-active" : "status-inactive"}">${p.active ? "Active" : "Inactive"}</span></td>
            <td><button type="button" class="btn btn-secondary btn-xs" data-view-patient="${api.escapeHtml(p.id)}">Open Record</button></td>
          </tr>`
        )
        .join("");

      patientsState.hidden = true;
      patientsTableWrap.hidden = false;
      patientsPagination.hidden = false;
      const totalPages = Math.max(page.totalPages || 1, 1);
      patientsPageInfo.textContent = `Page ${(page.number || 0) + 1} of ${totalPages} (${page.totalElements || list.length} total)`;
      patientsPrevBtn.disabled = Boolean(page.first);
      patientsNextBtn.disabled = Boolean(page.last);
    } catch (err) {
      patientsState.textContent = err?.message || "Failed to load patients.";
    }
  }

  patientSearchBtn.addEventListener("click", () => {
    patientPage = 0;
    loadPatients();
  });
  patientActiveFilter.addEventListener("change", () => {
    patientPage = 0;
    loadPatients();
  });
  patientsPrevBtn.addEventListener("click", () => {
    if (patientPage > 0) {
      patientPage -= 1;
      loadPatients();
    }
  });
  patientsNextBtn.addEventListener("click", () => {
    patientPage += 1;
    loadPatients();
  });

  patientsTbody.addEventListener("click", (event) => {
    const btn = event.target.closest("button[data-view-patient]");
    if (btn) openPatientRecord(btn.dataset.viewPatient);
  });

  async function openPatientRecord(patientId) {
    patientDetailEmpty.hidden = true;
    patientDetailWrap.hidden = false;
    patientEditForm.hidden = true;
    showAlert(patientDetailError, "");
    patientDetailPane.innerHTML = `<div class="slot-meta">Loading patient profile...</div>`;
    patientRxList.innerHTML = "";
    patientConsentHistory.innerHTML = "";
    patientRxLoadMoreWrap.hidden = true;

    try {
      const [p, consents] = await Promise.all([
        api.get(`/api/v1/patients/${encodeURIComponent(patientId)}`),
        api.get(`/api/v1/patients/${encodeURIComponent(patientId)}/consents`),
      ]);
      selectedPatient = p;
      patientRecordActions.hidden = false;
      patientDeactivateBtn.hidden = !p.active;

      patientDetailPane.innerHTML = `
        <div class="kv-row"><span>Full Name</span><strong>${api.escapeHtml(p.fullName)}</strong></div>
        <div class="kv-row"><span>Phone</span><strong class="mono">${api.escapeHtml(p.phone)}</strong></div>
        <div class="kv-row"><span>Email</span><strong>${api.escapeHtml(p.email || "—")}</strong></div>
        <div class="kv-row"><span>Date of Birth</span><strong>${api.escapeHtml(p.dateOfBirth ? api.formatDateOnly(p.dateOfBirth) : "—")}</strong></div>
        <div class="kv-row"><span>Gender</span><strong>${api.escapeHtml(p.gender || "—")}</strong></div>
        <div class="kv-row"><span>Address</span><strong>${api.escapeHtml(p.address || "—")}</strong></div>
        <div class="kv-row"><span>Status</span><span class="status-pill ${p.active ? "status-active" : "status-inactive"}">${p.active ? "Active" : "Inactive"}</span></div>
      `;

      const consentList = Array.isArray(consents) ? consents : [];
      patientConsentHistory.innerHTML =
        consentList.length === 0
          ? `<div class="slot-meta">No consent records yet.</div>`
          : consentList
              .slice(0, 8)
              .map(
                (c) => `
                <div class="kv-row">
                  <span>${api.escapeHtml(c.consentType)}</span>
                  <span>
                    <span class="status-pill ${c.granted ? "status-granted" : "status-withdrawn"}">${c.granted ? "GRANTED" : "WITHDRAWN"}</span>
                    <span class="slot-meta"> · ${api.escapeHtml(api.formatDateTimeIST(c.recordedAt))}</span>
                  </span>
                </div>`
              )
              .join("");

      patientRxPage = 0;
      await loadPatientPrescriptions(patientId, { append: false });
    } catch (err) {
      showAlert(patientDetailError, err?.message || "Failed to load patient record.");
    }
  }

  async function loadPatientPrescriptions(patientId, { append = false } = {}) {
    if (!append) {
      patientRxState.textContent = "Loading prescription history...";
      patientRxState.hidden = false;
      patientRxList.innerHTML = "";
    }
    patientRxLoadMoreWrap.hidden = true;

    try {
      const page = await api.get(
        `/api/v1/patients/${encodeURIComponent(patientId)}/prescriptions?page=${patientRxPage}&size=10&sort=prescribedAt,desc`
      );
      const list = Array.isArray(page?.content) ? page.content : [];
      patientRxTotal.textContent = `${page?.totalElements ?? list.length} total`;
      patientRxHasNext = !Boolean(page?.last);

      if (!append && list.length === 0) {
        patientRxState.textContent = "No prescriptions recorded for this patient yet.";
        patientRxState.hidden = false;
        return;
      }

      patientRxState.hidden = true;
      const html = list.map((rx) => renderRxHistoryCard(rx)).join("");
      if (append) {
        patientRxList.insertAdjacentHTML("beforeend", html);
      } else {
        patientRxList.innerHTML = html;
      }
      patientRxLoadMoreWrap.hidden = !patientRxHasNext;
    } catch (err) {
      patientRxState.textContent = err?.message || "Failed to load prescription history.";
      patientRxState.hidden = false;
    }
  }

  patientRxLoadMoreBtn.addEventListener("click", async () => {
    if (!selectedPatient || !patientRxHasNext) return;
    patientRxPage += 1;
    patientRxLoadMoreBtn.disabled = true;
    try {
      await loadPatientPrescriptions(selectedPatient.id, { append: true });
    } finally {
      patientRxLoadMoreBtn.disabled = false;
    }
  });

  patientEditToggleBtn.addEventListener("click", () => {
    if (!selectedPatient) return;
    document.getElementById("ep-name").value = selectedPatient.fullName || "";
    document.getElementById("ep-phone").value = selectedPatient.phone || "";
    document.getElementById("ep-email").value = selectedPatient.email || "";
    document.getElementById("ep-dob").value = selectedPatient.dateOfBirth || "";
    document.getElementById("ep-gender").value = selectedPatient.gender || "";
    document.getElementById("ep-address").value = selectedPatient.address || "";
    patientEditForm.hidden = !patientEditForm.hidden;
  });

  epCancelBtn.addEventListener("click", () => {
    patientEditForm.hidden = true;
  });

  patientEditForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!selectedPatient) return;
    showAlert(patientDetailError, "");
    const payload = {
      fullName: document.getElementById("ep-name").value.trim(),
      phone: document.getElementById("ep-phone").value.trim(),
      email: document.getElementById("ep-email").value.trim() || null,
      dateOfBirth: document.getElementById("ep-dob").value || null,
      gender: document.getElementById("ep-gender").value || null,
      address: document.getElementById("ep-address").value.trim() || null,
    };
    if (!payload.fullName || !payload.phone) {
      showAlert(patientDetailError, "Full name and phone are required.");
      return;
    }
    epSubmitBtn.disabled = true;
    try {
      await api.patch(`/api/v1/patients/${encodeURIComponent(selectedPatient.id)}`, payload);
      patientEditForm.hidden = true;
      showAlert(dashboardAlert, "Patient record updated.", "success");
      await Promise.all([loadPatients(), openPatientRecord(selectedPatient.id)]);
    } catch (err) {
      showAlert(patientDetailError, err?.message || "Failed to update patient.");
    } finally {
      epSubmitBtn.disabled = false;
    }
  });

  patientDeactivateBtn.addEventListener("click", async () => {
    if (!selectedPatient) return;
    const confirmed = await askConfirm({
      title: "Deactivate Patient",
      message: `Deactivate ${selectedPatient.fullName}? Only an administrator can reactivate a deactivated patient record.`,
      confirmLabel: "Deactivate",
      danger: true,
    });
    if (!confirmed) return;

    patientDeactivateBtn.disabled = true;
    try {
      await api.patch(`/api/v1/patients/${encodeURIComponent(selectedPatient.id)}/deactivate`);
      showAlert(dashboardAlert, "Patient deactivated.", "success");
      await Promise.all([loadPatients(), openPatientRecord(selectedPatient.id)]);
    } catch (err) {
      showAlert(patientDetailError, err?.message || "Failed to deactivate patient.");
    } finally {
      patientDeactivateBtn.disabled = false;
    }
  });

  // Availability tab
  function resetAvailabilityForm() {
    editingAvailabilityId = null;
    availFormTitle.textContent = "Add Availability Window";
    avSubmitBtn.textContent = "Add Window";
    avCancelEditBtn.hidden = true;
    document.getElementById("av-day").value = "MONDAY";
    document.getElementById("av-start").value = "09:00";
    document.getElementById("av-end").value = "17:00";
  }

  avCancelEditBtn.addEventListener("click", resetAvailabilityForm);

  async function loadAvailability() {
    availState.textContent = "Loading availability...";
    availState.hidden = false;
    availTableWrap.hidden = true;
    try {
      const list = await api.get("/api/v1/doctor-availability");
      const items = Array.isArray(list) ? list : [];
      if (items.length === 0) {
        availState.textContent = "No availability windows configured.";
        return;
      }
      availTbody.innerHTML = items
        .map(
          (w) => `
          <tr>
            <td><strong>${api.escapeHtml(w.dayOfWeek)}</strong></td>
            <td>${api.escapeHtml(api.formatTimeIST(w.startTime))}</td>
            <td>${api.escapeHtml(api.formatTimeIST(w.endTime))}</td>
            <td><span class="status-pill ${w.active ? "status-active" : "status-inactive"}">${w.active ? "Active" : "Inactive"}</span></td>
            <td>
              <div class="table-actions">
                <button type="button" class="btn btn-secondary btn-xs" data-av-edit="${api.escapeHtml(w.id)}">Edit</button>
                <button type="button" class="btn btn-secondary btn-xs" data-av-toggle="${api.escapeHtml(w.id)}" data-active="${!w.active}">${w.active ? "Disable" : "Enable"}</button>
                <button type="button" class="btn btn-danger btn-xs" data-av-del="${api.escapeHtml(w.id)}">Delete</button>
              </div>
            </td>
          </tr>`
        )
        .join("");
      availState.hidden = true;
      availTableWrap.hidden = false;
    } catch (err) {
      availState.textContent = err?.message || "Failed to load availability.";
    }
  }

  availRefreshBtn.addEventListener("click", loadAvailability);

  availCreateForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    showAlert(availError, "");
    const startVal = document.getElementById("av-start").value;
    const endVal = document.getElementById("av-end").value;
    if (!startVal || !endVal) {
      showAlert(availError, "Start and end times are required.");
      return;
    }
    const payload = {
      dayOfWeek: document.getElementById("av-day").value,
      startTime: startVal.length === 5 ? `${startVal}:00` : startVal,
      endTime: endVal.length === 5 ? `${endVal}:00` : endVal,
    };
    avSubmitBtn.disabled = true;
    try {
      if (editingAvailabilityId) {
        await api.put(`/api/v1/doctor-availability/${encodeURIComponent(editingAvailabilityId)}`, payload);
        showAlert(dashboardAlert, "Availability window updated.", "success");
        resetAvailabilityForm();
      } else {
        await api.post("/api/v1/doctor-availability", payload);
        showAlert(dashboardAlert, "Availability window added.", "success");
      }
      await loadAvailability();
    } catch (err) {
      showAlert(availError, err?.message || "Could not save availability.");
    } finally {
      avSubmitBtn.disabled = false;
    }
  });

  availTbody.addEventListener("click", async (event) => {
    const editBtn = event.target.closest("button[data-av-edit]");
    if (editBtn) {
      showAlert(availError, "");
      try {
        const w = await api.get(`/api/v1/doctor-availability/${encodeURIComponent(editBtn.dataset.avEdit)}`);
        editingAvailabilityId = w.id;
        availFormTitle.textContent = "Edit Availability Window";
        avSubmitBtn.textContent = "Save Changes";
        avCancelEditBtn.hidden = false;
        document.getElementById("av-day").value = w.dayOfWeek;
        document.getElementById("av-start").value = String(w.startTime || "").slice(0, 5);
        document.getElementById("av-end").value = String(w.endTime || "").slice(0, 5);
      } catch (err) {
        showAlert(availError, err?.message || "Could not load availability window.");
      }
      return;
    }

    const toggleBtn = event.target.closest("button[data-av-toggle]");
    if (toggleBtn) {
      toggleBtn.disabled = true;
      try {
        await api.patch(`/api/v1/doctor-availability/${encodeURIComponent(toggleBtn.dataset.avToggle)}/active`, {
          active: toggleBtn.dataset.active === "true",
        });
        await loadAvailability();
      } catch (err) {
        showAlert(availError, err?.message || "Could not update status.");
        toggleBtn.disabled = false;
      }
      return;
    }

    const delBtn = event.target.closest("button[data-av-del]");
    if (delBtn) {
      const confirmed = await askConfirm({
        title: "Delete Availability Window",
        message: "Delete this weekly availability window?",
        confirmLabel: "Delete",
        danger: true,
      });
      if (!confirmed) return;

      delBtn.disabled = true;
      try {
        await api.del(`/api/v1/doctor-availability/${encodeURIComponent(delBtn.dataset.avDel)}`);
        if (editingAvailabilityId === delBtn.dataset.avDel) {
          resetAvailabilityForm();
        }
        await loadAvailability();
      } catch (err) {
        showAlert(availError, err?.message || "Could not delete availability.");
        delBtn.disabled = false;
      }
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
          `Access denied: your account has role ${result.actualRole}, which cannot access the Doctor portal.`
        );
        return;
      }
      loginPassword.value = "";
      showDashboard(result.user);
    } catch (err) {
      showAlert(loginError, err?.message || "Login failed.");
    } finally {
      loginSubmitBtn.disabled = false;
      loginSubmitBtn.textContent = "Sign In to Doctor Portal";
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
      showLoginGate(`Access denied: signed-in role ${user?.role || "unknown"} cannot access the Doctor portal.`);
    },
  });
})();
