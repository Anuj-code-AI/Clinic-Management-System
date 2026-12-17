(() => {
  const api = window.ClinicApi;
  const auth = window.ClinicAuth;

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

  const tabBtns = Array.from(document.querySelectorAll(".tab-btn"));
  const tabPanels = {
    queue: document.getElementById("tab-queue"),
    patients: document.getElementById("tab-patients"),
    availability: document.getElementById("tab-availability"),
  };

  // Queue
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

  // Consultation & Prescription
  const consultEmpty = document.getElementById("consult-empty");
  const consultPane = document.getElementById("consult-pane");
  const consultError = document.getElementById("consult-error");
  const cGrantWaBtn = document.getElementById("c-grant-wa-btn");
  const cWithdrawWaBtn = document.getElementById("c-withdraw-wa-btn");

  const rxCreateForm = document.getElementById("rx-create-form");
  const rxCreateBtn = document.getElementById("rx-create-btn");
  const rxDetailPane = document.getElementById("rx-detail-pane");
  const rxStatusPill = document.getElementById("rx-status-pill");
  const rxFinalizeBtn = document.getElementById("rx-finalize-btn");
  const rxVoidBtn = document.getElementById("rx-void-btn");
  const rxItemsList = document.getElementById("rx-items-list");
  const rxAddItemForm = document.getElementById("rx-add-item-form");
  const rxiAddBtn = document.getElementById("rxi-add-btn");
  const rxDeliveryPane = document.getElementById("rx-delivery-pane");
  const rxSendWaBtn = document.getElementById("rx-send-wa-btn");
  const rxRefreshDeliveryBtn = document.getElementById("rx-refresh-delivery-btn");
  const rxDeliveryConsentNote = document.getElementById("rx-delivery-consent-note");
  const rxDeliveryStatus = document.getElementById("rx-delivery-status");

  // Patients tab
  const patientSearchInput = document.getElementById("patient-search-input");
  const patientSearchBtn = document.getElementById("patient-search-btn");
  const patientsState = document.getElementById("patients-state");
  const patientsTableWrap = document.getElementById("patients-table-wrap");
  const patientsTbody = document.getElementById("patients-tbody");
  const patientDetailEmpty = document.getElementById("patient-detail-empty");
  const patientDetailPane = document.getElementById("patient-detail-pane");

  // Availability tab
  const availRefreshBtn = document.getElementById("avail-refresh-btn");
  const availState = document.getElementById("avail-state");
  const availTableWrap = document.getElementById("avail-table-wrap");
  const availTbody = document.getElementById("avail-tbody");
  const availError = document.getElementById("avail-error");
  const availCreateForm = document.getElementById("avail-create-form");
  const avSubmitBtn = document.getElementById("av-submit-btn");

  let pollTimer = null;
  let activeTab = "queue";
  let pendingCancelId = null;
  let activeQueueEntry = null;
  let activePrescription = null;
  let activeWaConsentGranted = false;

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
    if (s === "waiting" || s === "reserved" || s === "draft" || s === "pending") return "status-waiting";
    if (s === "in_consultation" || s === "queued" || s === "submitted") return "status-in-progress";
    if (s === "completed" || s === "finalized" || s === "delivered" || s === "active") return "status-completed";
    if (s === "cancelled" || s === "voided" || s === "failed" || s === "inactive") return "status-cancelled";
    return "status-skipped";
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
    const name = user.username || "Doctor";
    navUserAvatar.textContent = name.charAt(0).toUpperCase();
    navUserName.textContent = name;
    navUserRole.textContent = user.role;

    queueDateInput.value = api.getTodayIST();
    loadQueue();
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

  tabBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      activeTab = btn.dataset.tab;
      tabBtns.forEach((b) => b.classList.toggle("active", b === btn));
      Object.entries(tabPanels).forEach(([key, panel]) => {
        panel.hidden = key !== activeTab;
      });
      if (activeTab === "queue") loadQueue();
      if (activeTab === "patients") loadPatients();
      if (activeTab === "availability") loadAvailability();
    });
  });

  // Queue
  async function loadQueue({ silent = false } = {}) {
    if (!silent) {
      queueState.textContent = "Loading queue...";
      queueState.hidden = false;
      queueTableWrap.hidden = true;
    }

    const params = new URLSearchParams({ page: "0", size: "50", sort: "queueNumber,asc" });
    if (queueDateInput.value) params.set("date", queueDateInput.value);
    if (queueStatusFilter.value) params.set("status", queueStatusFilter.value);
    if (queueSourceFilter.value) params.set("source", queueSourceFilter.value);
    if (queueSearchInput.value.trim()) params.set("search", queueSearchInput.value.trim());

    try {
      const pageData = await api.get(`/api/v1/queue?${params.toString()}`);
      const items = Array.isArray(pageData?.content) ? pageData.content : [];
      queueLastUpdated.textContent = `Updated ${api.formatDateTimeIST(new Date().toISOString())}`;

      if (items.length === 0) {
        queueState.textContent = "No queue entries match the current filters.";
        queueState.hidden = false;
        queueTableWrap.hidden = true;
        return;
      }

      queueTbody.innerHTML = items
        .map((entry) => {
          const canCheckIn = entry.status === "RESERVED";
          const canStart = entry.status === "WAITING";
          const canComplete = entry.status === "IN_CONSULTATION";
          const canSkip = entry.status === "RESERVED" || entry.status === "WAITING";
          const canCancel = entry.status === "RESERVED" || entry.status === "WAITING" || entry.status === "SKIPPED";

          return `
            <tr>
              <td><strong>#${api.escapeHtml(entry.queueNumber)}</strong></td>
              <td>
                <div>${api.escapeHtml(entry.patientName)}</div>
                <div class="slot-meta mono">${api.escapeHtml(entry.patientPhone)}</div>
              </td>
              <td>${api.escapeHtml(entry.source)}</td>
              <td><span class="status-pill ${statusPillClass(entry.status)}">${api.escapeHtml(entry.status)}</span></td>
              <td>
                <div class="table-actions">
                  ${canCheckIn ? `<button type="button" class="btn btn-secondary btn-xs" data-qaction="check-in" data-id="${api.escapeHtml(entry.id)}">Check In</button>` : ""}
                  ${canStart ? `<button type="button" class="btn btn-primary btn-xs" data-qaction="start" data-id="${api.escapeHtml(entry.id)}" data-patient="${api.escapeHtml(entry.patientId)}">Start</button>` : ""}
                  ${canComplete ? `<button type="button" class="btn btn-primary btn-xs" data-qaction="complete" data-id="${api.escapeHtml(entry.id)}">Complete</button>` : ""}
                  <button type="button" class="btn btn-secondary btn-xs" data-consult="${api.escapeHtml(entry.id)}" data-patient="${api.escapeHtml(entry.patientId)}">Consult / Rx</button>
                  ${canSkip ? `<button type="button" class="btn btn-secondary btn-xs" data-qaction="skip" data-id="${api.escapeHtml(entry.id)}">Skip</button>` : ""}
                  ${canCancel ? `<button type="button" class="btn btn-danger btn-xs" data-qaction="cancel" data-id="${api.escapeHtml(entry.id)}">Cancel</button>` : ""}
                </div>
              </td>
            </tr>`;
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
    const consultBtn = event.target.closest("button[data-consult]");
    if (consultBtn) {
      openConsultation(consultBtn.dataset.consult, consultBtn.dataset.patient);
      return;
    }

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
      await api.patch(`/api/v1/queue/${encodeURIComponent(id)}/${action}`);
      showAlert(dashboardAlert, `Queue action '${action}' completed.`, "success");
      await loadQueue();
      if (action === "start" && actionBtn.dataset.patient) {
        await openConsultation(id, actionBtn.dataset.patient);
      }
    } catch (err) {
      showAlert(dashboardAlert, err?.message || "Queue action failed.");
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
  async function openConsultation(queueEntryId, patientId) {
    activeQueueEntry = { id: queueEntryId, patientId };
    consultEmpty.hidden = true;
    consultPane.hidden = false;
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

      await loadPrescriptionForQueueEntry(queueEntryId);
    } catch (err) {
      showAlert(consultError, err?.message || "Failed to load consultation details.");
    }
  }

  async function recordWaConsent(granted) {
    if (!activeQueueEntry) return;
    try {
      await api.post(`/api/v1/patients/${encodeURIComponent(activeQueueEntry.patientId)}/consents`, {
        consentType: "WHATSAPP_PRESCRIPTION_DELIVERY",
        granted,
      });
      await openConsultation(activeQueueEntry.id, activeQueueEntry.patientId);
      showAlert(dashboardAlert, `WhatsApp delivery consent ${granted ? "granted" : "withdrawn"}.`, "success");
    } catch (err) {
      showAlert(consultError, err?.message || "Could not update consent.");
    }
  }

  cGrantWaBtn.addEventListener("click", () => recordWaConsent(true));
  cWithdrawWaBtn.addEventListener("click", () => recordWaConsent(false));

  async function loadPrescriptionForQueueEntry(queueEntryId) {
    activePrescription = null;
    rxCreateForm.hidden = true;
    rxDetailPane.hidden = true;
    rxDeliveryPane.hidden = true;

    try {
      const rx = await api.get(`/api/v1/prescriptions/queue-entry/${encodeURIComponent(queueEntryId)}`);
      renderPrescription(rx);
    } catch (err) {
      if (err?.status === 404) {
        rxCreateForm.reset();
        rxCreateForm.hidden = false;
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

    rxFinalizeBtn.hidden = !isDraft;
    rxVoidBtn.hidden = !(isDraft || isFinalized);
    rxAddItemForm.hidden = !isDraft;

    const items = Array.isArray(rx.items) ? rx.items : [];
    if (items.length === 0) {
      rxItemsList.innerHTML = `<div class="state-box" style="padding: 0.75rem;">No medicines added yet.</div>`;
    } else {
      rxItemsList.innerHTML = items
        .map(
          (item) => `
          <div class="kv-row" style="align-items: center;">
            <div>
              <strong>${api.escapeHtml(item.medicineName)}</strong>
              <div class="slot-meta">
                ${api.escapeHtml(item.dosage)} · ${api.escapeHtml(item.frequency)}
                ${item.durationDays ? ` · ${api.escapeHtml(item.durationDays)} days` : ""}
                · Qty ${api.escapeHtml(item.quantity)}
                ${item.instructions ? ` · ${api.escapeHtml(item.instructions)}` : ""}
              </div>
            </div>
            ${isDraft ? `<button type="button" class="btn btn-danger btn-xs" data-remove-item="${api.escapeHtml(item.id)}">Remove</button>` : ""}
          </div>`
        )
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
      renderPrescription(updated);
    } catch (err) {
      showAlert(consultError, err?.message || "Could not add medicine item.");
    } finally {
      rxiAddBtn.disabled = false;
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
    if (!window.confirm("Finalize this prescription? You will no longer be able to edit items.")) return;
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
    if (!window.confirm("Void this prescription? This action cannot be undone.")) return;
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

  // Patients tab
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
            <td><button type="button" class="btn btn-secondary btn-xs" data-view-patient="${api.escapeHtml(p.id)}">Details</button></td>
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
  patientsTbody.addEventListener("click", async (event) => {
    const btn = event.target.closest("button[data-view-patient]");
    if (!btn) return;
    patientDetailEmpty.hidden = true;
    patientDetailPane.hidden = false;
    patientDetailPane.innerHTML = "Loading...";
    try {
      const p = await api.get(`/api/v1/patients/${encodeURIComponent(btn.dataset.viewPatient)}`);
      patientDetailPane.innerHTML = `
        <div class="kv-row"><span>Full Name</span><strong>${api.escapeHtml(p.fullName)}</strong></div>
        <div class="kv-row"><span>Phone</span><strong class="mono">${api.escapeHtml(p.phone)}</strong></div>
        <div class="kv-row"><span>Email</span><strong>${api.escapeHtml(p.email || "—")}</strong></div>
        <div class="kv-row"><span>Date of Birth</span><strong>${api.escapeHtml(p.dateOfBirth ? api.formatDateOnly(p.dateOfBirth) : "—")}</strong></div>
        <div class="kv-row"><span>Gender</span><strong>${api.escapeHtml(p.gender || "—")}</strong></div>
        <div class="kv-row"><span>Address</span><strong>${api.escapeHtml(p.address || "—")}</strong></div>
      `;
    } catch (err) {
      patientDetailPane.innerHTML = `<div class="alert alert-error">${api.escapeHtml(err?.message || "Failed to load patient.")}</div>`;
    }
  });

  // Availability tab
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
    avSubmitBtn.disabled = true;
    try {
      await api.post("/api/v1/doctor-availability", {
        dayOfWeek: document.getElementById("av-day").value,
        startTime: startVal.length === 5 ? `${startVal}:00` : startVal,
        endTime: endVal.length === 5 ? `${endVal}:00` : endVal,
      });
      await loadAvailability();
      showAlert(dashboardAlert, "Availability window added.", "success");
    } catch (err) {
      showAlert(availError, err?.message || "Could not add availability.");
    } finally {
      avSubmitBtn.disabled = false;
    }
  });

  availTbody.addEventListener("click", async (event) => {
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
      if (!window.confirm("Delete this availability window?")) return;
      delBtn.disabled = true;
      try {
        await api.del(`/api/v1/doctor-availability/${encodeURIComponent(delBtn.dataset.avDel)}`);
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
