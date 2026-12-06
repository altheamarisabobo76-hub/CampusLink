/* CampusLink - notifications */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const listEl = document.getElementById("notificationList");
  const statsEl = document.getElementById("notificationStats");
  let rows = [];

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3"><div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") + "</div></div>";
  }

  function typeIcon(type) {
    const value = String(type || "").toUpperCase();
    if (value.indexOf("GRADE") >= 0) return "grades";
    if (value.indexOf("ATTEND") >= 0) return "attendance";
    if (value.indexOf("SCHEDULE") >= 0) return "schedules";
    if (value.indexOf("ANNOUNCE") >= 0) return "announcements";
    if (value.indexOf("ENROLL") >= 0) return "enrollments";
    return "notifications";
  }

  function filtered() {
    const q = document.getElementById("notificationSearch").value.trim().toLowerCase();
    const read = document.getElementById("notificationReadFilter").value;
    const type = document.getElementById("notificationTypeFilter").value;
    return rows.filter(function (n) {
      if (read === "unread" && n.read) return false;
      if (read === "read" && !n.read) return false;
      if (type && n.type !== type) return false;
      if (q && (n.title + " " + n.message).toLowerCase().indexOf(q) < 0) return false;
      return true;
    });
  }

  function render() {
    const unread = rows.filter(function (n) { return !n.read; }).length;
    statsEl.innerHTML =
      statCard("Total notifications", rows.length, "All time", "notifications") +
      statCard("Unread", unread, "Need your attention", "mail", unread ? "accent-rose" : "accent-teal") +
      statCard("Read", rows.length - unread, "Already reviewed", "check", "accent-amber") +
      statCard("Latest", rows.length ? UI.relativeTime(rows[0].createdAt) : "—", "Most recent alert", "clock", "accent-violet");

    const list = filtered();
    listEl.innerHTML = list.length ? list.map(function (n) {
      return '<div class="card-surface p-3 mb-2 notification-row' + (n.read ? "" : " unread") + '">' +
        '<div class="d-flex gap-3 align-items-start">' +
        '<div class="stat-icon mb-0" style="width:40px;height:40px;border-radius:11px;flex:none;">' + UI.icon(typeIcon(n.type)) + "</div>" +
        '<div class="flex-grow-1 min-w-0">' +
        '<div class="d-flex flex-wrap align-items-center gap-2">' +
        '<div class="fw-semibold">' + UI.escapeHtml(n.title) + "</div>" +
        (n.read ? "" : '<span class="badge-soft red">Unread</span>') +
        '<span class="badge-soft gray">' + UI.escapeHtml(UI.prettyEnum(n.type || "general")) + "</span>" +
        "</div>" +
        '<div class="text-muted-2 mt-1" style="font-size:.84rem;line-height:1.55;">' + UI.escapeHtml(n.message) + "</div>" +
        '<div class="meta mt-2" style="font-size:.72rem;color:#94a3b8;">' + UI.fmtDateTime(n.createdAt) +
        (n.readAt ? " · read " + UI.relativeTime(n.readAt) : "") + "</div>" +
        "</div>" +
        '<div class="d-flex gap-1">' +
        (n.read ? "" : '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="read" data-id="' + n.id + '" title="Mark read">' + UI.icon("check") + "</button>") +
        '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + n.id + '" title="Delete">' + UI.icon("trash") + "</button>" +
        "</div></div></div>";
    }).join("") : '<div class="card-surface">' + UI.emptyState("No notifications", "New alerts about grades, attendance, schedules and announcements will appear here.") + "</div>";
  }

  async function load() {
    listEl.innerHTML = '<div class="text-center py-5 text-muted-2"><span class="spinner-border spinner-border-sm me-2"></span>Loading notifications...</div>';
    try {
      rows = await api("/notifications");
      rows.sort(function (a, b) { return String(b.createdAt).localeCompare(String(a.createdAt)); });
      const types = [];
      rows.forEach(function (n) {
        if (n.type && types.indexOf(n.type) < 0) types.push(n.type);
      });
      const typeSelect = document.getElementById("notificationTypeFilter");
      const current = typeSelect.value;
      typeSelect.innerHTML = '<option value="">All types</option>' + types.map(function (t) {
        return '<option value="' + UI.escapeHtml(t) + '">' + UI.escapeHtml(UI.prettyEnum(t)) + "</option>";
      }).join("");
      typeSelect.value = current;
      render();
      if (window.App && App.refreshUnread) App.refreshUnread();
    } catch (error) {
      listEl.innerHTML = '<div class="card-surface p-4 text-center text-muted-2">' + UI.escapeHtml(error.message) + "</div>";
      Page.showError(error);
    }
  }

  document.getElementById("notificationApplyBtn").addEventListener("click", render);
  document.getElementById("notificationResetBtn").addEventListener("click", function () {
    document.getElementById("notificationSearch").value = "";
    document.getElementById("notificationReadFilter").value = "";
    document.getElementById("notificationTypeFilter").value = "";
    render();
  });
  document.getElementById("notificationSearch").addEventListener("input", UI.debounce(render, 250));
  document.getElementById("notificationReadFilter").addEventListener("change", render);
  document.getElementById("notificationTypeFilter").addEventListener("change", render);
  document.getElementById("refreshNotificationsBtn").addEventListener("click", load);

  document.getElementById("markAllReadBtn").addEventListener("click", async function () {
    const unread = rows.filter(function (n) { return !n.read; }).length;
    if (!unread) {
      UI.toast("You have no unread notifications.", "info");
      return;
    }
    try {
      await api("/notifications/read-all", { method: "PUT" });
      Page.success("All notifications marked as read.");
      load();
    } catch (error) { Page.showError(error); }
  });

  listEl.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (n) { return n.id === id; });
    if (!row) return;
    if (action === "read") {
      try {
        await api("/notifications/" + id + "/read", { method: "PUT" });
        load();
      } catch (error) { Page.showError(error); }
    }
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete notification?",
        message: "Remove \"" + row.title + "\" from your notifications?",
        confirmText: "Delete notification"
      });
      if (!ok) return;
      try {
        await api("/notifications/" + id, { method: "DELETE" });
        Page.success("Notification deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  App.initPage(load);
})();
