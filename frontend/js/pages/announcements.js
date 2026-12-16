/* CampusLink - announcements */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const listEl = document.getElementById("announcementList");
  const form = document.getElementById("announcementForm");
  const modalEl = document.getElementById("announcementModal");
  const canPublish = Page.can(["INSTRUCTOR", "ADMIN", "SYSTEM_ADMIN"]);
  const isStudent = Page.isStudent();
  let rows = [];
  let currentId = null;

  if (!canPublish) {
    document.getElementById("addAnnouncementBtn").classList.add("d-none");
    document.getElementById("announcementFilterBar").classList.add("d-none");
    document.getElementById("announcementDescription").textContent = "Bulletins and notices shared with you by your instructors and the administration.";
  } else if (Page.isInstructor()) {
    document.getElementById("announcementDescription").textContent = "Post updates to your classes and read campus-wide notices.";
  }

  function filters() {
    return {
      q: document.getElementById("announcementSearch").value.trim(),
      audience: document.getElementById("announcementAudienceFilter").value,
      status: document.getElementById("announcementStatusFilter").value
    };
  }

  function excerpt(text, length) {
    const value = String(text || "");
    return value.length > length ? value.slice(0, length) + "…" : value;
  }

  function card(a) {
    const scope = a.scheduleId
      ? '<span class="badge-soft blue">' + UI.escapeHtml(a.subjectCode || "Class") + " " + UI.escapeHtml(a.section || "") + "</span>"
      : "";
    const actions = a.editable
      ? '<div class="d-flex gap-1">' +
        '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + a.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
        '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + a.id + '" title="Delete">' + UI.icon("trash") + "</button></div>"
      : "";
    return '<div class="announcement-card card-surface p-3 mb-3 priority-' + UI.escapeHtml(a.priority) + '">' +
      '<div class="d-flex flex-wrap align-items-start justify-content-between gap-2">' +
      '<div class="min-w-0">' +
      '<div class="d-flex flex-wrap align-items-center gap-2 mb-1">' +
      '<h3 class="mb-0" style="font-size:1rem;font-weight:750;">' + UI.escapeHtml(a.title) + "</h3>" +
      UI.badge(a.priority) + UI.badge(a.status) + scope +
      "</div>" +
      '<div class="text-muted-2" style="font-size:.78rem;">' + UI.escapeHtml(a.authorName) +
      " · " + UI.escapeHtml(UI.prettyEnum(a.authorRole)) +
      " · " + UI.relativeTime(a.publishedAt || a.createdAt) +
      (a.expiresAt ? " · expires " + UI.fmtDateTime(a.expiresAt) : "") + "</div>" +
      "</div>" + actions + "</div>" +
      '<div class="announcement-body mt-2" style="font-size:.86rem;line-height:1.6;">' + UI.escapeHtml(a.content) + "</div>" +
      '<div class="d-flex flex-wrap gap-2 mt-2"><span class="badge-soft gray">Audience: ' + UI.escapeHtml(UI.prettyEnum(a.targetAudience)) + "</span></div>" +
      "</div>";
  }

  async function load() {
    listEl.innerHTML = '<div class="text-center py-5 text-muted-2"><span class="spinner-border spinner-border-sm me-2"></span>Loading announcements...</div>';
    try {
      const query = canPublish ? filters() : { q: document.getElementById("announcementSearch").value.trim() };
      rows = await api("/announcements" + Page.query(query));
      listEl.innerHTML = rows.length ? rows.map(card).join("")
        : '<div class="card-surface">' + UI.emptyState("No announcements", canPublish
          ? "Create an announcement to reach students and instructors."
          : "You are all caught up. New notices will appear here.") + "</div>";
    } catch (error) {
      listEl.innerHTML = '<div class="card-surface p-4 text-center text-muted-2">' + UI.escapeHtml(error.message) + "</div>";
      Page.showError(error);
    }
  }

  async function loadSchedules() {
    const select = document.getElementById("announcementSchedule");
    try {
      const list = await api(Page.isInstructor() ? "/schedules/my" : "/schedules");
      Page.fillSelect(select, list, "id", function (s) {
        return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " + s.startTime;
      }, "No class — campus-wide");
    } catch (error) {
      Page.showError(error);
    }
  }

  function toLocalInput(value) {
    if (!value) return "";
    const text = String(value);
    return text.length >= 16 ? text.slice(0, 16) : text;
  }

  async function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("announcementFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("announcementId").value = "";
    document.getElementById("announcementAudience").value = "ALL";
    document.getElementById("announcementPriority").value = "NORMAL";
    document.getElementById("announcementStatus").value = "PUBLISHED";
    await loadSchedules();

    if (row) {
      currentId = row.id;
      document.getElementById("announcementModalTitle").textContent = "Edit announcement";
      document.getElementById("announcementId").value = row.id;
      document.getElementById("announcementTitle").value = row.title;
      document.getElementById("announcementContent").value = row.content;
      document.getElementById("announcementAudience").value = row.targetAudience;
      document.getElementById("announcementPriority").value = row.priority;
      document.getElementById("announcementStatus").value = row.status;
      document.getElementById("announcementSchedule").value = row.scheduleId || "";
      document.getElementById("announcementExpires").value = toLocalInput(row.expiresAt);
      document.getElementById("announcementSaveBtn").textContent = "Save changes";
    } else {
      currentId = null;
      document.getElementById("announcementModalTitle").textContent = "New announcement";
      document.getElementById("announcementSaveBtn").textContent = "Publish announcement";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  document.getElementById("addAnnouncementBtn").addEventListener("click", function () {
    openForm(null).catch(Page.showError);
  });

  document.getElementById("announcementSearchBtn").addEventListener("click", load);
  document.getElementById("announcementResetBtn").addEventListener("click", function () {
    document.getElementById("announcementSearch").value = "";
    document.getElementById("announcementAudienceFilter").value = "";
    document.getElementById("announcementStatusFilter").value = "";
    load();
  });
  document.getElementById("announcementSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  listEl.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button || !canPublish) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row) return;
    if (action === "edit") return openForm(row).catch(Page.showError);
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete announcement?",
        message: "Delete \"" + row.title + "\"? Readers will no longer see it.",
        confirmText: "Delete announcement"
      });
      if (!ok) return;
      try {
        await api("/announcements/" + id, { method: "DELETE" });
        Page.success("Announcement deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("announcementFormAlert").innerHTML = "";
    if (!form.checkValidity()) {
      form.classList.add("was-validated");
      return;
    }
    const scheduleValue = document.getElementById("announcementSchedule").value;
    const expires = document.getElementById("announcementExpires").value;
    const body = {
      title: document.getElementById("announcementTitle").value.trim(),
      content: document.getElementById("announcementContent").value.trim(),
      targetAudience: document.getElementById("announcementAudience").value,
      priority: document.getElementById("announcementPriority").value,
      status: document.getElementById("announcementStatus").value
    };
    if (scheduleValue) body.scheduleId = Number(scheduleValue);
    if (expires) body.expiresAt = expires.length === 16 ? expires + ":00" : expires;
    const save = document.getElementById("announcementSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/announcements/" + currentId, { method: "PUT", body: body });
        Page.success("Announcement updated.");
      } else {
        await api("/announcements", { method: "POST", body: body });
        Page.success("Announcement created.");
      }
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("announcementFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () {
    if (isStudent) {
      document.getElementById("announcementAudienceFilterWrap").classList.add("d-none");
      document.getElementById("announcementStatusFilterWrap").classList.add("d-none");
    }
    load();
  });
})();
