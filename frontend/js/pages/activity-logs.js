/* CampusLink - activity logs */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("activityTableBody");
  const statsEl = document.getElementById("activityStats");
  const countEl = document.getElementById("activityCount");
  let rows = [];

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3"><div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") + "</div></div>";
  }

  function iso(value) {
    if (!value) return "";
    return value.length === 16 ? value + ":00" : value;
  }

  function filters() {
    return {
      q: document.getElementById("activitySearch").value.trim(),
      action: document.getElementById("activityAction").value.trim(),
      from: iso(document.getElementById("activityFrom").value),
      to: iso(document.getElementById("activityTo").value),
      limit: 200
    };
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(6);
    try {
      rows = await api("/activity-logs" + Page.query(filters()));
      const users = {};
      const actions = {};
      rows.forEach(function (r) {
        users[r.userId || "system"] = true;
        actions[r.action] = (actions[r.action] || 0) + 1;
      });
      const topAction = Object.keys(actions).sort(function (a, b) { return actions[b] - actions[a]; })[0] || "—";
      statsEl.innerHTML =
        statCard("Log entries", rows.length, "Within the current filter", "activity") +
        statCard("Distinct users", Object.keys(users).length, "Including system events", "users", "accent-teal") +
        statCard("Most frequent action", UI.prettyEnum(topAction), (actions[topAction] || 0) + " occurrences", "reports", "accent-amber") +
        statCard("Latest activity", rows.length ? UI.relativeTime(rows[0].createdAt) : "—", "Most recent entry", "clock", "accent-violet");

      tbody.innerHTML = rows.length ? rows.map(function (r) {
        return "<tr>" +
          '<td><div class="user-cell"><div class="avatar">' + UI.initials(r.fullName) + "</div>" +
          '<div class="min-w-0"><div class="u-name">' + UI.escapeHtml(r.fullName) + "</div>" +
          '<div class="u-sub">@' + UI.escapeHtml(r.username) + "</div></div></div></td>" +
          "<td>" + UI.badge(r.action) + "</td>" +
          '<td class="text-muted-2" style="font-size:.78rem;">' + UI.escapeHtml(r.entityType || "—") +
          (r.entityId ? " #" + UI.escapeHtml(r.entityId) : "") + "</td>" +
          '<td style="font-size:.8rem;max-width:360px;">' + UI.escapeHtml(r.description || "—") + "</td>" +
          '<td class="text-muted-2" style="font-size:.74rem;">' + UI.escapeHtml(r.ipAddress || "—") + "</td>" +
          '<td class="text-muted-2 text-nowrap" style="font-size:.76rem;">' + UI.fmtDateTime(r.createdAt) + "</td>" +
          "</tr>";
      }).join("") : Page.emptyRow(6, "No activity found", "Adjust the search, action or date range.");
      countEl.textContent = rows.length + (rows.length === 1 ? " log entry" : " log entries");
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(6, "Unable to load activity logs", error.message);
      statsEl.innerHTML = "";
      Page.showError(error);
    }
  }

  document.getElementById("activityApplyBtn").addEventListener("click", load);
  document.getElementById("activityRefreshBtn").addEventListener("click", load);
  document.getElementById("activityResetBtn").addEventListener("click", function () {
    document.getElementById("activitySearch").value = "";
    document.getElementById("activityAction").value = "";
    document.getElementById("activityFrom").value = "";
    document.getElementById("activityTo").value = "";
    load();
  });
  document.getElementById("activitySearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });
  document.getElementById("activityAction").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  App.initPage(load);
})();
