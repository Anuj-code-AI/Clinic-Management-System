(() => {
  "use strict";

  function mount(container, options = {}) {
    const api = window.ClinicApi;
    const ui = window.ClinicUi;
    const allowManualDispense = Boolean(options.allowManualDispense);
    const notify = typeof options.notify === "function" ? options.notify : () => {};
    const onStockChanged = typeof options.onStockChanged === "function" ? options.onStockChanged : () => {};

    if (!container || !api) {
      return {
        refresh: async () => {},
        handleSseStockUpdated: () => {},
      };
    }

    const uid = `stock-${Math.random().toString(36).slice(2, 8)}`;
    container.innerHTML = `
      <div class="kpi-strip" style="margin-bottom: 1rem;" aria-label="Stock Summary">
        <div class="kpi-card">
          <span class="kpi-label">Active Items</span>
          <span id="${uid}-kpi-total" class="kpi-value">0</span>
          <span class="kpi-meta">Total in catalogue</span>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">Low Stock</span>
          <span id="${uid}-kpi-low" class="kpi-value">0</span>
          <span class="kpi-meta">At or below reorder</span>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">Out of Stock</span>
          <span id="${uid}-kpi-out" class="kpi-value">0</span>
          <span class="kpi-meta">Zero quantity</span>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">Expired</span>
          <span id="${uid}-kpi-expired" class="kpi-value">0</span>
          <span class="kpi-meta">Needs write-off</span>
        </div>
      </div>

      <div class="panel">
        <div class="panel-header">
          <div>
            <h2>Stock Management</h2>
            <span id="${uid}-updated" class="slot-meta"></span>
          </div>
          <div class="table-actions">
            <button type="button" id="${uid}-create-btn" class="btn btn-primary btn-xs">+ Add Stock Item</button>
            <button type="button" id="${uid}-refresh-btn" class="btn btn-secondary btn-xs">Refresh</button>
          </div>
        </div>

        <div class="toolbar">
          <input type="search" id="${uid}-search" placeholder="Search medicine or item name..." aria-label="Search stock items" />
          <select id="${uid}-filter" aria-label="Filter stock status">
            <option value="ALL">All Items</option>
            <option value="LOW">Low Stock</option>
            <option value="OUT">Out of Stock</option>
            <option value="EXPIRED">Expired</option>
          </select>
        </div>

        <div id="${uid}-state" class="state-box" hidden></div>
        <div id="${uid}-table-wrap" class="table-wrap" hidden>
          <table class="data-table">
            <thead>
              <tr>
                <th>Item Name</th>
                <th>Unit</th>
                <th>Qty on Hand</th>
                <th>Reorder Level</th>
                <th>Expiry Date</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody id="${uid}-tbody"></tbody>
          </table>
        </div>
      </div>

      <!-- Create Stock Item Modal -->
      <div id="${uid}-create-modal" class="modal-backdrop" hidden>
        <div class="modal-card" role="dialog" aria-modal="true" aria-labelledby="${uid}-create-title">
          <h3 id="${uid}-create-title">Add Stock Item</h3>
          <form id="${uid}-create-form" style="margin-top: 0.75rem;" novalidate>
            <div class="form-grid">
              <div class="form-field full">
                <label for="${uid}-create-name">Medicine / Item Name *</label>
                <input type="text" id="${uid}-create-name" maxlength="150" placeholder="e.g., Ashwagandha Churna 100g" required />
              </div>
              <div class="form-field">
                <label for="${uid}-create-unit">Unit *</label>
                <input type="text" id="${uid}-create-unit" list="${uid}-unit-list" maxlength="30" placeholder="tablet, bottle, strip..." required />
                <datalist id="${uid}-unit-list">
                  <option value="tablet"></option>
                  <option value="capsule"></option>
                  <option value="bottle"></option>
                  <option value="strip"></option>
                  <option value="ml"></option>
                  <option value="pack"></option>
                </datalist>
              </div>
              <div class="form-field">
                <label for="${uid}-create-reorder">Reorder Level *</label>
                <input type="number" id="${uid}-create-reorder" min="0" max="1000000" value="5" required />
              </div>
              <div class="form-field full">
                <label for="${uid}-create-expiry">Expiry Date (Optional)</label>
                <input type="date" id="${uid}-create-expiry" />
              </div>
            </div>
            <div id="${uid}-create-error" class="alert alert-error" style="margin-top: 0.75rem;" hidden></div>
            <div class="modal-actions">
              <button type="button" id="${uid}-create-cancel" class="btn btn-secondary btn-xs">Cancel</button>
              <button type="submit" id="${uid}-create-submit" class="btn btn-primary btn-xs">Create Item</button>
            </div>
          </form>
        </div>
      </div>

      <!-- Stock Movement Modal (Receive / Adjust / Write Off) -->
      <div id="${uid}-move-modal" class="modal-backdrop" hidden>
        <div class="modal-card" role="dialog" aria-modal="true" aria-labelledby="${uid}-move-title">
          <h3 id="${uid}-move-title">Update Stock</h3>
          <p id="${uid}-move-subtitle" class="portal-subtitle" style="margin-top: 0.35rem;"></p>
          <form id="${uid}-move-form" style="margin-top: 0.75rem;" novalidate>
            <div class="form-grid">
              <div id="${uid}-move-dir-wrap" class="form-field full" hidden>
                <label for="${uid}-move-dir">Adjustment Direction *</label>
                <select id="${uid}-move-dir">
                  <option value="true">Increase (+)</option>
                  <option value="false">Decrease (-)</option>
                </select>
              </div>
              <div class="form-field full">
                <label for="${uid}-move-qty">Quantity *</label>
                <input type="number" id="${uid}-move-qty" min="1" max="1000000" required />
              </div>
              <div class="form-field full">
                <label id="${uid}-move-reason-label" for="${uid}-move-reason">Reason</label>
                <input type="text" id="${uid}-move-reason" maxlength="255" placeholder="Enter reason or batch note" />
              </div>
            </div>
            <div id="${uid}-move-warn" class="alert alert-warning" style="margin-top: 0.75rem;" hidden></div>
            <div id="${uid}-move-error" class="alert alert-error" style="margin-top: 0.75rem;" hidden></div>
            <div class="modal-actions">
              <button type="button" id="${uid}-move-cancel" class="btn btn-secondary btn-xs">Cancel</button>
              <button type="submit" id="${uid}-move-submit" class="btn btn-primary btn-xs">Confirm</button>
            </div>
          </form>
        </div>
      </div>

      <!-- Manual Dispense Modal (Staff Only) -->
      <div id="${uid}-dispense-modal" class="modal-backdrop" hidden>
        <div class="modal-card" role="dialog" aria-modal="true" aria-labelledby="${uid}-dispense-title">
          <h3 id="${uid}-dispense-title">Manual Dispense</h3>
          <p class="portal-subtitle" style="margin-top: 0.35rem;">
            Standalone stock issue without a prescription record.
          </p>
          <div class="kv-list" style="margin-top: 0.75rem;">
            <div class="kv-row"><span>Item</span><strong id="${uid}-dispense-item-name">—</strong></div>
            <div class="kv-row"><span>Available Qty</span><strong id="${uid}-dispense-avail" class="mono">0</strong></div>
          </div>
          <form id="${uid}-dispense-form" style="margin-top: 0.75rem;" novalidate>
            <div class="form-grid">
              <div class="form-field full">
                <label for="${uid}-dispense-qty">Quantity to Dispense *</label>
                <input type="number" id="${uid}-dispense-qty" min="1" max="1000000" required />
              </div>
              <div class="form-field full">
                <label for="${uid}-dispense-reason">Reason / Notes *</label>
                <input type="text" id="${uid}-dispense-reason" maxlength="255" placeholder="e.g., Walk-in purchase, Clinic use" required />
              </div>
            </div>
            <div id="${uid}-dispense-error" class="alert alert-error" style="margin-top: 0.75rem;" hidden></div>
            <div class="modal-actions">
              <button type="button" id="${uid}-dispense-cancel" class="btn btn-secondary btn-xs">Cancel</button>
              <button type="submit" id="${uid}-dispense-submit" class="btn btn-primary btn-xs">Confirm Manual Dispense</button>
            </div>
          </form>
        </div>
      </div>

      <!-- Movement History Modal -->
      <div id="${uid}-history-modal" class="modal-backdrop" hidden>
        <div class="modal-card modal-card-lg" role="dialog" aria-modal="true" aria-labelledby="${uid}-history-title">
          <div class="panel-header">
            <div>
              <h3 id="${uid}-history-title">Stock Movement History</h3>
              <div id="${uid}-history-subtitle" class="slot-meta"></div>
            </div>
            <button type="button" id="${uid}-history-refresh" class="btn btn-secondary btn-xs">Refresh</button>
          </div>
          <div id="${uid}-history-state" class="state-box" hidden></div>
          <div id="${uid}-history-wrap" class="table-wrap" style="margin-top: 0.75rem;" hidden>
            <table class="data-table">
              <thead>
                <tr>
                  <th>Timestamp</th>
                  <th>Type</th>
                  <th>Delta</th>
                  <th>Qty After</th>
                  <th>Reason</th>
                  <th>Performed By</th>
                </tr>
              </thead>
              <tbody id="${uid}-history-tbody"></tbody>
            </table>
          </div>
          <div class="modal-actions">
            <button type="button" id="${uid}-history-close" class="btn btn-secondary btn-xs">Close</button>
          </div>
        </div>
      </div>
    `;

    const el = (suffix) => document.getElementById(`${uid}-${suffix}`);

    const kpiTotal = el("kpi-total");
    const kpiLow = el("kpi-low");
    const kpiOut = el("kpi-out");
    const kpiExpired = el("kpi-expired");
    const updatedEl = el("updated");
    const createBtn = el("create-btn");
    const refreshBtn = el("refresh-btn");
    const searchInput = el("search");
    const filterSelect = el("filter");
    const stateEl = el("state");
    const tableWrap = el("table-wrap");
    const tbody = el("tbody");

    const createModal = el("create-modal");
    const createForm = el("create-form");
    const createName = el("create-name");
    const createUnit = el("create-unit");
    const createReorder = el("create-reorder");
    const createExpiry = el("create-expiry");
    const createError = el("create-error");
    const createCancel = el("create-cancel");
    const createSubmit = el("create-submit");

    const moveModal = el("move-modal");
    const moveTitle = el("move-title");
    const moveSubtitle = el("move-subtitle");
    const moveForm = el("move-form");
    const moveDirWrap = el("move-dir-wrap");
    const moveDir = el("move-dir");
    const moveQty = el("move-qty");
    const moveReasonLabel = el("move-reason-label");
    const moveReason = el("move-reason");
    const moveWarn = el("move-warn");
    const moveError = el("move-error");
    const moveCancel = el("move-cancel");
    const moveSubmit = el("move-submit");

    const dispenseModal = el("dispense-modal");
    const dispenseItemName = el("dispense-item-name");
    const dispenseAvail = el("dispense-avail");
    const dispenseForm = el("dispense-form");
    const dispenseQty = el("dispense-qty");
    const dispenseReason = el("dispense-reason");
    const dispenseError = el("dispense-error");
    const dispenseCancel = el("dispense-cancel");
    const dispenseSubmit = el("dispense-submit");

    const historyModal = el("history-modal");
    const historySubtitle = el("history-subtitle");
    const historyRefresh = el("history-refresh");
    const historyState = el("history-state");
    const historyWrap = el("history-wrap");
    const historyTbody = el("history-tbody");
    const historyClose = el("history-close");

    let allItems = [];
    let lowItems = [];
    let activeMoveState = null; // { item, type }
    let activeDispenseItem = null;
    let activeHistoryItem = null;

    function showAlert(box, message) {
      if (!box) return;
      if (!message) {
        box.hidden = true;
        box.textContent = "";
      } else {
        box.hidden = false;
        box.textContent = message;
      }
    }

    function stockStatusInfo(item) {
      if (item.expired) {
        return { label: "Expired", cls: "status-cancelled" };
      }
      if (item.quantityOnHand <= 0) {
        return { label: "Out of Stock", cls: "status-cancelled" };
      }
      if (item.lowStock) {
        return { label: "Low Stock", cls: "status-skipped" };
      }
      return { label: "In Stock", cls: "status-completed" };
    }

    function renderSummary() {
      kpiTotal.textContent = String(allItems.length);
      kpiLow.textContent = String(lowItems.length);
      kpiOut.textContent = String(allItems.filter((i) => Number(i.quantityOnHand) <= 0).length);
      kpiExpired.textContent = String(allItems.filter((i) => Boolean(i.expired)).length);
    }

    function renderTable() {
      const q = searchInput.value.trim().toLowerCase();
      const filter = filterSelect.value || "ALL";

      let sourceList = filter === "LOW" ? lowItems : allItems;
      if (filter === "OUT") {
        sourceList = allItems.filter((i) => Number(i.quantityOnHand) <= 0);
      } else if (filter === "EXPIRED") {
        sourceList = allItems.filter((i) => Boolean(i.expired));
      }

      const filtered = q
        ? sourceList.filter((i) => String(i.name || "").toLowerCase().includes(q))
        : sourceList;

      if (filtered.length === 0) {
        if (ui) {
          ui.renderEmpty(stateEl, "No stock items match the current filters.", "Try clearing your search or adding a new stock item.");
        } else {
          stateEl.textContent = "No stock items match the current filters.";
          stateEl.hidden = false;
        }
        tableWrap.hidden = true;
        return;
      }

      tbody.innerHTML = filtered
        .map((item) => {
          const st = stockStatusInfo(item);
          const warnText = item.expired
            ? `<div class="slot-meta" style="color: var(--danger, #b91c1c);">Expired — write off recommended</div>`
            : Number(item.quantityOnHand) <= 0
              ? `<div class="slot-meta" style="color: var(--danger, #b91c1c);">Zero stock available</div>`
              : "";
          const canManual = allowManualDispense && !item.expired && Number(item.quantityOnHand) > 0;
          const canWriteOff = Number(item.quantityOnHand) > 0;

          return `
            <tr>
              <td>
                <strong>${api.escapeHtml(item.name)}</strong>
                ${warnText}
              </td>
              <td>${api.escapeHtml(item.unit)}</td>
              <td class="mono"><strong>${api.escapeHtml(item.quantityOnHand)}</strong></td>
              <td class="mono">${api.escapeHtml(item.reorderLevel)}</td>
              <td class="mono">${item.expiryDate ? api.escapeHtml(api.formatDateOnly(item.expiryDate)) : "—"}</td>
              <td><span class="status-pill ${st.cls}">${api.escapeHtml(st.label)}</span></td>
              <td>
                <div class="table-actions">
                  <button type="button" class="btn btn-primary btn-xs" data-stock-action="RECEIVE" data-id="${api.escapeHtml(item.id)}">Receive</button>
                  <button type="button" class="btn btn-secondary btn-xs" data-stock-action="ADJUST" data-id="${api.escapeHtml(item.id)}">Adjust</button>
                  <button type="button" class="btn btn-secondary btn-xs" data-stock-action="WRITE_OFF" data-id="${api.escapeHtml(item.id)}" ${canWriteOff ? "" : "disabled"}>Write Off</button>
                  <button type="button" class="btn btn-secondary btn-xs" data-stock-action="HISTORY" data-id="${api.escapeHtml(item.id)}">History</button>
                  ${allowManualDispense ? `<button type="button" class="btn btn-danger btn-xs" data-stock-action="MANUAL_DISPENSE" data-id="${api.escapeHtml(item.id)}" ${canManual ? "" : "disabled"}>Manual Dispense</button>` : ""}
                </div>
              </td>
            </tr>
          `;
        })
        .join("");

      stateEl.hidden = true;
      tableWrap.hidden = false;
    }

    async function refresh({ silent = false } = {}) {
      if (!silent) {
        if (ui) {
          ui.renderLoading(stateEl, "Loading stock items...");
        } else {
          stateEl.textContent = "Loading stock items...";
          stateEl.hidden = false;
        }
        tableWrap.hidden = true;
      }

      try {
        const [items, low] = await Promise.all([
          api.get("/api/v1/stock/items"),
          api.get("/api/v1/stock/items/low"),
        ]);
        allItems = Array.isArray(items) ? items : [];
        lowItems = Array.isArray(low) ? low : [];
        updatedEl.textContent = `Updated ${api.formatDateTimeIST(new Date().toISOString())}`;
        renderSummary();
        renderTable();
      } catch (err) {
        if (ui) {
          ui.renderError(stateEl, err?.message || "Failed to load stock items.");
        } else {
          stateEl.textContent = err?.message || "Failed to load stock items.";
          stateEl.hidden = false;
        }
        tableWrap.hidden = true;
      }
    }

    function openMoveModal(item, type) {
      activeMoveState = { item, type };
      moveForm.reset();
      showAlert(moveError, "");
      showAlert(moveWarn, "");

      if (type === "RECEIVE") {
        moveTitle.textContent = "Receive Stock";
        moveSubtitle.textContent = `${item.name} (Current: ${item.quantityOnHand} ${item.unit})`;
        moveDirWrap.hidden = true;
        moveReasonLabel.textContent = "Reason / Batch Note (Optional)";
        moveReason.required = false;
        moveReason.placeholder = "e.g., Supplier delivery";
        moveSubmit.className = "btn btn-primary btn-xs";
        moveSubmit.textContent = "Receive Stock";
      } else if (type === "ADJUST") {
        moveTitle.textContent = "Adjust Stock";
        moveSubtitle.textContent = `${item.name} (Current: ${item.quantityOnHand} ${item.unit})`;
        moveDirWrap.hidden = false;
        moveDir.value = "true";
        moveReasonLabel.textContent = "Reason *";
        moveReason.required = true;
        moveReason.placeholder = "e.g., Physical count correction";
        moveSubmit.className = "btn btn-primary btn-xs";
        moveSubmit.textContent = "Apply Adjustment";
        showAlert(moveWarn, "Stock adjustments are logged in movement history.");
      } else {
        moveTitle.textContent = "Write Off Stock";
        moveSubtitle.textContent = `${item.name} (Available: ${item.quantityOnHand} ${item.unit})`;
        moveDirWrap.hidden = true;
        moveReasonLabel.textContent = "Write-Off Reason *";
        moveReason.required = true;
        moveReason.placeholder = "e.g., Expired stock, Damaged";
        moveSubmit.className = "btn btn-danger btn-xs";
        moveSubmit.textContent = "Confirm Write-Off";
        showAlert(moveWarn, "This permanently deducts stock from inventory.");
      }

      moveModal.hidden = false;
      moveQty.focus();
    }

    function openManualDispenseModal(item) {
      if (!allowManualDispense) return;
      activeDispenseItem = item;
      dispenseForm.reset();
      showAlert(dispenseError, "");
      dispenseItemName.textContent = `${item.name} (${item.unit})`;
      dispenseAvail.textContent = `${item.quantityOnHand} ${item.unit}`;
      dispenseQty.max = String(item.quantityOnHand);
      dispenseModal.hidden = false;
      dispenseQty.focus();
    }

    async function loadHistoryForActiveItem() {
      if (!activeHistoryItem) return;
      if (ui) {
        ui.renderLoading(historyState, "Loading movement history...");
      } else {
        historyState.textContent = "Loading movement history...";
        historyState.hidden = false;
      }
      historyWrap.hidden = true;

      try {
        const movements = await api.get(`/api/v1/stock/items/${encodeURIComponent(activeHistoryItem.id)}/movements`);
        const list = Array.isArray(movements) ? movements : [];
        if (list.length === 0) {
          if (ui) {
            ui.renderEmpty(historyState, "No stock movements recorded yet.");
          } else {
            historyState.textContent = "No stock movements recorded yet.";
            historyState.hidden = false;
          }
          historyWrap.hidden = true;
          return;
        }

        historyTbody.innerHTML = list
          .map((m) => {
            const deltaStr = Number(m.delta) > 0 ? `+${m.delta}` : String(m.delta);
            const performedBy = m.performedBy ? String(m.performedBy).slice(0, 8) : "—";
            return `
              <tr>
                <td>${api.escapeHtml(api.formatDateTimeIST(m.createdAt))}</td>
                <td><span class="status-pill status-neutral">${api.escapeHtml(m.type)}</span></td>
                <td class="mono"><strong>${api.escapeHtml(deltaStr)}</strong></td>
                <td class="mono">${api.escapeHtml(m.quantityAfter)}</td>
                <td>${api.escapeHtml(m.reason || "—")}</td>
                <td class="mono" title="${api.escapeHtml(m.performedBy || "")}">${api.escapeHtml(performedBy)}</td>
              </tr>
            `;
          })
          .join("");

        historyState.hidden = true;
        historyWrap.hidden = false;
      } catch (err) {
        if (ui) {
          ui.renderError(historyState, err?.message || "Failed to load movement history.");
        } else {
          historyState.textContent = err?.message || "Failed to load movement history.";
          historyState.hidden = false;
        }
        historyWrap.hidden = true;
      }
    }

    async function openHistoryModal(item) {
      activeHistoryItem = item;
      historySubtitle.textContent = `${item.name} · Current Qty: ${item.quantityOnHand} ${item.unit}`;
      historyModal.hidden = false;
      await loadHistoryForActiveItem();
    }

    createBtn.addEventListener("click", () => {
      createForm.reset();
      createReorder.value = "5";
      showAlert(createError, "");
      createModal.hidden = false;
      createName.focus();
    });

    createCancel.addEventListener("click", () => {
      createModal.hidden = true;
    });

    createForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      showAlert(createError, "");

      const name = createName.value.trim();
      const unit = createUnit.value.trim();
      const reorderLevel = Number(createReorder.value);
      const expiryDate = createExpiry.value ? createExpiry.value : null;

      if (!name || !unit) {
        showAlert(createError, "Item name and unit are required.");
        return;
      }
      if (!Number.isInteger(reorderLevel) || reorderLevel < 0) {
        showAlert(createError, "Reorder level must be a non-negative integer.");
        return;
      }

      createSubmit.disabled = true;
      try {
        await api.post("/api/v1/stock/items", { name, unit, reorderLevel, expiryDate });
        createModal.hidden = true;
        notify(`Stock item "${name}" created.`, "success");
        await refresh();
        onStockChanged();
      } catch (err) {
        showAlert(createError, err?.message || "Failed to create stock item.");
      } finally {
        createSubmit.disabled = false;
      }
    });

    moveCancel.addEventListener("click", () => {
      moveModal.hidden = true;
      activeMoveState = null;
    });

    moveForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      if (!activeMoveState) return;
      showAlert(moveError, "");

      const { item, type } = activeMoveState;
      const quantity = Number(moveQty.value);
      const reason = moveReason.value.trim();

      if (!Number.isInteger(quantity) || quantity <= 0) {
        showAlert(moveError, "Quantity must be a positive whole number.");
        return;
      }
      if ((type === "ADJUST" || type === "WRITE_OFF") && !reason) {
        showAlert(moveError, "A reason is required for this stock operation.");
        return;
      }
      if (type === "WRITE_OFF" && quantity > Number(item.quantityOnHand)) {
        showAlert(moveError, `Cannot write off more than available stock (${item.quantityOnHand}).`);
        return;
      }
      if (type === "ADJUST" && moveDir.value === "false" && quantity > Number(item.quantityOnHand)) {
        showAlert(moveError, `Cannot decrease more than available stock (${item.quantityOnHand}).`);
        return;
      }

      const body = { type, quantity, reason: reason || null };
      if (type === "ADJUST") {
        body.increase = moveDir.value === "true";
      }

      moveSubmit.disabled = true;
      try {
        const res = await api.post(`/api/v1/stock/items/${encodeURIComponent(item.id)}/movements`, body);
        moveModal.hidden = true;
        activeMoveState = null;
        notify(`Stock updated. New quantity: ${res?.quantityAfter ?? "—"}.`, "success");
        await refresh();
        if (!historyModal.hidden && activeHistoryItem?.id === item.id) {
          await loadHistoryForActiveItem();
        }
        onStockChanged();
      } catch (err) {
        showAlert(moveError, err?.message || "Failed to update stock.");
      } finally {
        moveSubmit.disabled = false;
      }
    });

    dispenseCancel.addEventListener("click", () => {
      dispenseModal.hidden = true;
      activeDispenseItem = null;
    });

    dispenseForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      if (!activeDispenseItem || !allowManualDispense) return;
      showAlert(dispenseError, "");

      const item = activeDispenseItem;
      const quantity = Number(dispenseQty.value);
      const reason = dispenseReason.value.trim();

      if (!Number.isInteger(quantity) || quantity <= 0) {
        showAlert(dispenseError, "Dispense quantity must be a positive whole number.");
        return;
      }
      if (quantity > Number(item.quantityOnHand)) {
        showAlert(dispenseError, `Insufficient stock. Available: ${item.quantityOnHand} ${item.unit}.`);
        return;
      }
      if (!reason) {
        showAlert(dispenseError, "Reason / notes are required for manual dispensing.");
        return;
      }

      dispenseSubmit.disabled = true;
      try {
        const movement = await api.post(
          `/api/v1/stock/items/${encodeURIComponent(item.id)}/manual-dispense`,
          { quantity, reason }
        );
        dispenseModal.hidden = true;
        activeDispenseItem = null;
        const deltaStr = movement?.delta != null ? movement.delta : -quantity;
        notify(
          `Manual dispense recorded (${deltaStr} ${item.unit}). New quantity: ${movement?.quantityAfter ?? "—"}.`,
          "success"
        );
        await refresh();
        if (!historyModal.hidden && activeHistoryItem?.id === item.id) {
          await loadHistoryForActiveItem();
        }
        onStockChanged();
      } catch (err) {
        showAlert(dispenseError, err?.message || "Manual dispense failed.");
      } finally {
        dispenseSubmit.disabled = false;
      }
    });

    historyClose.addEventListener("click", () => {
      historyModal.hidden = true;
      activeHistoryItem = null;
    });

    historyRefresh.addEventListener("click", () => {
      loadHistoryForActiveItem();
    });

    tbody.addEventListener("click", (event) => {
      const btn = event.target.closest("button[data-stock-action]");
      if (!btn) return;
      const item = allItems.find((i) => i.id === btn.dataset.id);
      if (!item) return;

      const action = btn.dataset.stockAction;
      if (action === "RECEIVE" || action === "ADJUST" || action === "WRITE_OFF") {
        openMoveModal(item, action);
      } else if (action === "HISTORY") {
        openHistoryModal(item);
      } else if (action === "MANUAL_DISPENSE") {
        openManualDispenseModal(item);
      }
    });

    searchInput.addEventListener("input", renderTable);
    filterSelect.addEventListener("change", renderTable);
    refreshBtn.addEventListener("click", () => refresh());

    document.addEventListener("keydown", (event) => {
      if (event.key !== "Escape") return;
      if (!createModal.hidden) createModal.hidden = true;
      else if (!moveModal.hidden) {
        moveModal.hidden = true;
        activeMoveState = null;
      } else if (!dispenseModal.hidden) {
        dispenseModal.hidden = true;
        activeDispenseItem = null;
      } else if (!historyModal.hidden) {
        historyModal.hidden = true;
        activeHistoryItem = null;
      }
    });

    return {
      refresh,
      handleSseStockUpdated: () => {
        if (!container.hidden) {
          refresh({ silent: true });
        }
        if (!historyModal.hidden && activeHistoryItem) {
          loadHistoryForActiveItem();
        }
      },
    };
  }

  window.ClinicStockUi = { mount };
})();
