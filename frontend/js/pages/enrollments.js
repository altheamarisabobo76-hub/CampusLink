/* CampusLink - enrollments */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("enrollmentsTableBody");
  const countEl = document.getElementById("enrollmentsCount");
  const form = document.getElementById("enrollmentForm");
  const modalEl = document.getElementById("enrollmentModal");
  const canManage = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  const isStudent = Page.isStudent();
  const isInstructor = Page.isInstructor();
  let rows = [];
  let currentId = null;

  if (!canManage) {
    document.getElementById("addEnrollmentBtn").classList.add("d-none");
  }
  if (isStudent) document.getElementById("enrollmentFilterBar").classList.add("d-none");
  if (isStudent) {
    document.getElementById("enrollmentDescription").textContent = "The class sections you are currently enrolled in.";
  }
  if (isInstructor) {
    document.getElementById("enrollmentDescription").textContent = "Students enrolled in the class sections you teach.";
  }

  function actions(row) {
    if (!canManage) return "";
    return '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
      '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Remove">' + UI.icon("trash") + "</button></div>";
  }

  function render() {
    tbody.innerHTML = rows.length ? rows.map(function (row) {
      return "<tr>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.studentName) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.studentNumber) + "</div></td>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.subjectCode) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.subjectName) + "</div></td>" +
        "<td><div>" + UI.escapeHtml(UI.prettyEnum(row.dayOfWeek)) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.startTime) + " – " + UI.escapeHtml(row.endTime) + "</div></td>" +
        "<td>" + UI.escapeHtml(row.section) + "</td>" +
        "<td><div>" + UI.escapeHtml(row.instructorName) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.roomName) + "</div></td>" +
        "<td>" + UI.badge(row.status) + "</td>" +
        '<td class="text-muted-2" style="font-size:.76rem;">' + UI.fmtDate(row.enrolledAt) + "</td>" +
        "<td>" + actions(row) + "</td></tr>";
    }).join("") : Page.emptyRow(8, "No enrollments found", isStudent
      ? "You are not enrolled in any class section yet."
      : "Adjust the filters to see more results.");
    countEl.textContent = rows.length + (rows.length === 1 ? " enrollment" : " enrollments");
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(8);
    try {
      if (!isStudent) {
        const params = {
          q: document.getElementById("enrollmentSearch").value.trim(),
          status: document.getElementById("enrollmentStatusFilter").value
        };
        rows = await api("/enrollments" + Page.query(params));
      } else {
        rows = await api("/enrollments/my");
      }
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(8, "Unable to load enrollments", error.message);
      Page.showError(error);
    }
  }

  async function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("enrollmentFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("enrollmentId").value = "";
    document.getElementById("enrollmentStatus").value = "ENROLLED";
    try {
      const results = await Promise.all([Page.students(), Page.schedules()]);
      Page.fillSelect(document.getElementById("enrollmentStudent"), results[0], "id", function (s) {
        return s.studentNumber + " — " + s.fullName + " (" + s.program + ")";
      }, "Select student", row && row.studentId);
      Page.fillSelect(document.getElementById("enrollmentSchedule"), results[1], "id", function (s) {
        return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " + s.startTime + "-" + s.endTime;
      }, "Select class schedule", row && row.scheduleId);
    } catch (error) {
      Page.showError(error);
      return;
    }
    if (row) {
      currentId = row.id;
      document.getElementById("enrollmentModalTitle").textContent = "Edit enrollment";
      document.getElementById("enrollmentId").value = row.id;
      UI.fillForm(form, row);
    } else {
      currentId = null;
      document.getElementById("enrollmentModalTitle").textContent = "Add enrollment";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  document.getElementById("addEnrollmentBtn").addEventListener("click", function () { openForm(null); });
  document.getElementById("enrollmentSearchBtn").addEventListener("click", load);
  document.getElementById("enrollmentResetBtn").addEventListener("click", function () {
    document.getElementById("enrollmentSearch").value = "";
    document.getElementById("enrollmentStatusFilter").value = "";
    load();
  });
  document.getElementById("enrollmentSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button || !canManage) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row) return;
    if (action === "edit") return openForm(row);
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Remove enrollment?",
        message: "Remove " + row.studentName + " from " + row.subjectCode + " " + row.section + "?",
        confirmText: "Remove enrollment"
      });
      if (!ok) return;
      try {
        await api("/enrollments/" + id, { method: "DELETE" });
        Page.success("Enrollment removed.");
        Page.clearCache("schedules");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("enrollmentFormAlert").innerHTML = "";
    if (!form.checkValidity()) { form.classList.add("was-validated"); return; }
    const body = UI.formToObject(form);
    body.studentId = Number(body.studentId);
    body.scheduleId = Number(body.scheduleId);
    const save = document.getElementById("enrollmentSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/enrollments/" + currentId, { method: "PUT", body: body });
        Page.success("Enrollment updated.");
      } else {
        await api("/enrollments", { method: "POST", body: body });
        Page.success("Student enrolled.");
      }
      Page.clearCache("schedules");
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("enrollmentFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () { load(); });
})();
