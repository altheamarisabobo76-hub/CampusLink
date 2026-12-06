/* CampusLink - integration monitor */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const statusCards = document.getElementById("integrationStatusCards");
  const eventStats = document.getElementById("integrationEventStats");
  const eventBody = document.getElementById("eventTableBody");
  const eventCount = document.getElementById("integrationEventCount");
  const queueDepthEl = document.getElementById("integrationQueueDepth");
  const systemInfoEl = document.getElementById("integrationSystemInfo");
  const detailModalEl = document.getElementById("eventDetailModal");
  let status = null;
  let events = [];
  let currentEvent = null;

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3"><div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") + "</div></div>";
  }

  function statusCard(title, value, detail, state) {
    const dotClass = state === true ? "up" : state === "warn" ? "warn" : "down";
    return '<div class="col-md-4"><div class="integration-status">' +
      '<span class="status-dot ' + dotClass + '"></span>' +
      '<div class="min-w-0"><div class="fw-semibold" style="font-size:.86rem;">' + UI.escapeHtml(title) + "</div>" +
      '<div class="text-muted-2" style="font-size:.76rem;">' + UI.escapeHtml(value) + "</div>" +
      (detail ? '<div class="text-muted-2" style="font-size:.7rem;">' + UI.escapeHtml(detail) + "</div>" : "") +
      "</div></div></div>";
  }

  function renderStatus() {
    if (!status) return;
    const rabbitState = status.rabbitEnabled ? (status.rabbitConnected ? true : "warn") : false;
    statusCards.innerHTML =
      statusCard("RabbitMQ broker",
        status.rabbitEnabled ? (status.rabbitConnected ? "Connected" : "Unreachable") : "Disabled by configuration",
        status.rabbitHost + ":" + status.rabbitPort + " · " + status.exchange,
        rabbitState) +
      statusCard("MySQL database",
        status.databaseConnected ? "Connected" : "Disconnected",
        status.databaseConnected ? status.databaseProduct + " " + status.databaseVersion : "Check the JDBC configuration",
        status.databaseConnected) +
      statusCard("Notification queue", status.queueName || "campuslink.notifications",
        status.rabbitConnected ? "Queue depth is reported below" : "Local fallback handles notifications",
        status.rabbitConnected ? true : "warn");

    eventStats.innerHTML =
      statCard("Total events", status.totalEvents, "All recorded domain events", "integration") +
      statCard("Published", status.publishedEvents, status.consumedEvents + " consumed", "mail", "accent-teal") +
      statCard("Fallback processed", status.fallbackEvents, "Handled while broker was down", "refresh", "accent-amber") +
      statCard("Failed", status.failedEvents, status.failedEvents ? "Review and retry" : "No failed events", "activity",
        status.failedEvents ? "accent-rose" : "accent-violet");

    const depth = status.queueDepth || {};
    const keys = Object.keys(depth);
    queueDepthEl.innerHTML = status.rabbitConnected
      ? (keys.length ? keys.map(function (key) {
        return '<div class="list-row"><div class="flex-grow-1"><div style="font-size:.82rem;font-weight:600;">' +
          UI.escapeHtml(UI.prettyEnum(key)) + '</div><div class="text-muted-2" style="font-size:.7rem;">' +
          UI.escapeHtml(key) + "</div></div>" +
          '<span class="badge-soft ' + (depth[key] > 0 ? "amber" : "gray") + '">' + depth[key] + " msg</span></div>";
      }).join("") : '<div class="text-muted-2" style="font-size:.8rem;">No queue information available.</div>')
      : '<div class="text-muted-2" style="font-size:.8rem;">Queue depth is unavailable because RabbitMQ is not connected. ' +
      "Events are processed by the local notification fallback.</div>";
  }

  function actions(row) {
    return '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="detail" data-id="' + row.id + '" title="View event">' + UI.icon("eye") + "</button>" +
      (row.status !== "CONSUMED"
        ? '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="retry" data-id="' + row.id + '" title="Retry">' + UI.icon("refresh") + "</button>"
        : "") + "</div>";
  }

  function renderEvents() {
    eventCount.textContent = events.length + (events.length === 1 ? " event" : " events");
    eventBody.innerHTML = events.length ? events.map(function (row) {
      return "<tr>" +
        '<td><div class="fw-semibold" style="font-size:.78rem;">' + UI.escapeHtml(row.eventType) + "</div>" +
        '<div class="text-muted-2" style="font-size:.68rem;word-break:break-all;">' + UI.escapeHtml(row.eventId) + "</div></td>" +
        '<td class="text-muted-2" style="font-size:.74rem;">' + UI.escapeHtml(row.routingKey) + "</td>" +
        "<td>" + UI.badge(row.status) + "</td>" +
        '<td class="text-center">' + (row.retryCount || 0) + "</td>" +
        '<td class="text-muted-2 text-nowrap" style="font-size:.74rem;">' + UI.fmtDateTime(row.createdAt) + "</td>" +
        "<td>" + actions(row) + "</td></tr>";
    }).join("") : Page.emptyRow(6, "No events found", "Adjust the search or status filter. Domain events appear here after grades, attendance, schedules or announcements change.");
  }

  async function loadSystemInfo() {
    try {
      const info = await api("/integration/system-info");
      systemInfoEl.innerHTML = Page.detailGrid([
        Page.detailItem("Application", UI.escapeHtml(info.application)),
        Page.detailItem("Version", UI.escapeHtml(info.version)),
        Page.detailItem("Java", UI.escapeHtml(info.javaVersion)),
        Page.detailItem("Operating system", UI.escapeHtml(info.operatingSystem)),
        Page.detailItem("Active profiles", UI.escapeHtml(info.activeProfiles)),
        Page.detailItem("Server time", UI.escapeHtml(UI.fmtDateTime(info.serverTime))),
        Page.detailItem("Database", UI.escapeHtml(info.database)),
        Page.detailItem("RabbitMQ", UI.escapeHtml(info.rabbitMq))
      ]);
    } catch (error) {
      systemInfoEl.innerHTML = '<div class="text-muted-2" style="font-size:.8rem;">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  async function loadStatus() {
    try {
      status = await api("/integration/status");
      renderStatus();
    } catch (error) {
      statusCards.innerHTML = '<div class="col-12"><div class="card-surface p-4 text-center text-muted-2">' +
        UI.escapeHtml(error.message) + "</div></div>";
      Page.showError(error);
    }
  }

  async function loadEvents() {
    eventBody.innerHTML = Page.loadingRow(6);
    try {
      events = await api("/integration/events" + Page.query({
        q: document.getElementById("eventSearch").value.trim(),
        status: document.getElementById("eventStatusFilter").value,
        limit: document.getElementById("eventLimit").value
      }));
      renderEvents();
    } catch (error) {
      events = [];
      eventBody.innerHTML = Page.emptyRow(6, "Unable to load events", error.message);
      Page.showError(error);
    }
  }

  async function openDetail(row) {
    currentEvent = row;
    const body = document.getElementById("eventDetailBody");
    body.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading event...</div>';
    document.getElementById("eventRetryBtn").classList.toggle("d-none", row.status === "CONSUMED");
    bootstrap.Modal.getOrCreateInstance(detailModalEl).show();
    try {
      const detail = await api("/integration/events/" + row.id);
      currentEvent = detail.event;
      let payload = detail.payload || "";
      try { payload = JSON.stringify(JSON.parse(payload), null, 2); } catch (e) { /* keep raw */ }
      body.innerHTML = Page.detailGrid([
        Page.detailItem("Event type", UI.escapeHtml(detail.event.eventType)),
        Page.detailItem("Status", UI.badge(detail.event.status)),
        Page.detailItem("Event ID", '<code style="font-size:.72rem;word-break:break-all;">' + UI.escapeHtml(detail.event.eventId) + "</code>", true),
        Page.detailItem("Routing key", UI.escapeHtml(detail.event.routingKey)),
        Page.detailItem("Retries", UI.escapeHtml(String(detail.event.retryCount || 0))),
        Page.detailItem("Created", UI.escapeHtml(UI.fmtDateTime(detail.event.createdAt))),
        Page.detailItem("Consumed", detail.event.consumedAt ? UI.escapeHtml(UI.fmtDateTime(detail.event.consumedAt)) : "—"),
        Page.detailItem("Error", detail.event.errorMessage ? UI.escapeHtml(detail.event.errorMessage) : "—", true)
      ]) +
        '<div class="mt-3"><div class="detail-label mb-1" style="color:#64748b;font-size:.7rem;text-transform:uppercase;letter-spacing:.7px;font-weight:700;">Payload</div>' +
        '<pre class="code-block mb-0">' + UI.escapeHtml(payload || "(empty payload)") + "</pre></div>";
    } catch (error) {
      body.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  async function retry(id, button) {
    if (button) UI.setLoading(button, true, "Retrying...");
    try {
      const result = await api("/integration/events/" + id + "/retry", { method: "POST" });
      UI.toast(result.message || "Event retried.", result.status === "FAILED" ? "danger" : "success", 5000);
      bootstrap.Modal.getOrCreateInstance(detailModalEl).hide();
      await Promise.all([loadStatus(), loadEvents()]);
    } catch (error) {
      Page.showError(error);
    } finally {
      if (button) UI.setLoading(button, false);
    }
  }

  document.getElementById("integrationRefreshBtn").addEventListener("click", function () {
    loadStatus();
    loadEvents();
    loadSystemInfo();
    UI.toast("Integration status refreshed.", "info", 2000);
  });

  document.getElementById("eventApplyBtn").addEventListener("click", loadEvents);
  document.getElementById("eventResetBtn").addEventListener("click", function () {
    document.getElementById("eventSearch").value = "";
    document.getElementById("eventStatusFilter").value = "";
    document.getElementById("eventLimit").value = "50";
    loadEvents();
  });
  document.getElementById("eventSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); loadEvents(); }
  });

  eventBody.addEventListener("click", function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = events.find(function (e) { return e.id === id; });
    if (!row) return;
    if (action === "detail") openDetail(row).catch(Page.showError);
    if (action === "retry") retry(id, button);
  });

  document.getElementById("eventRetryBtn").addEventListener("click", function () {
    if (!currentEvent) return;
    retry(currentEvent.id, this);
  });

  App.initPage(function () {
    loadStatus();
    loadEvents();
    loadSystemInfo();
  });
})();
