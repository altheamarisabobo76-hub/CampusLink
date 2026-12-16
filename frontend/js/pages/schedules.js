/* CampusLink - schedules and weekly timetable */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("schedulesTableBody");
  const weekEl = document.getElementById("scheduleWeek");
  const countEl = document.getElementById("scheduleCount");
  const form = document.getElementById("scheduleForm");
  const modalEl = document.getElementById("scheduleModal");
  const canManage = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  const canViewStudents = Page.can(["ADMIN", "SYSTEM_ADMIN", "INSTRUCTOR"]);
  const isStudent = Page.isStudent();
  let rows = [];
  let currentId = null;

  if (!canManage) {
    document.getElementById("addScheduleBtn").classList.add("d-none");
    document.getElementById("scheduleFilterBar").classList.add("d-none");
  }
  if (isStudent) {
    document.getElementById("scheduleDescription").textContent = "Your personal class timetable for the current semester.";
  } else if (!canManage) {
    document.getElementById("scheduleDescription").textContent = "Classes assigned to you this semester.";
  }

  function filters() {
    return {
      q: document.getElementById("scheduleSearch").value.trim(),
      day: document.getElementById("scheduleDayFilter").value,
      subjectId: document.getElementById("scheduleSubjectFilter").value,
      instructorId: document.getElementById("scheduleInstructorFilter").value
    };
  }

  function dayBucket(items) {
    const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
    return days.map(function (day) {
      return { day: day, items: items.filter(function (s) { return s.dayOfWeek === day; }) };
    });
  }

  function renderWeek() {
    const buckets = dayBucket(rows);
    weekEl.innerHTML = '<div class="week-grid">' + buckets.map(function (bucket) {
      return '<div class="week-col"><h6>' + UI.escapeHtml(UI.prettyEnum(bucket.day).slice(0, 3)) + "</h6>" +
        (bucket.items.length ? bucket.items.map(function (s) {
          return '<div class="week-item" style="border-left-color:' + (s.status === "INACTIVE" ? "#cbd5e1" : "#2563eb") + ';">' +
            '<div class="wa-subject">' + UI.escapeHtml(s.subjectCode) + "</div>" +
            '<div class="wa-meta">' + UI.escapeHtml(s.startTime) + "–" + UI.escapeHtml(s.endTime) + "</div>" +
            '<div class="wa-meta">' + UI.escapeHtml(s.section) + " · " + UI.escapeHtml(s.roomCode || "") + "</div>" +
            "</div>";
        }).join("") : '<div class="text-muted-2 text-center" style="font-size:.7rem;padding-top:1rem;">No class</div>') +
        "</div>";
    }).join("") + "</div>";
  }

  function actions(row) {
    let html = '<div class="d-flex justify-content-end gap-1">';
    if (canViewStudents) {
      html += '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="students" data-id="' + row.id + '" title="Enrolled students">' + UI.icon("students") + "</button>";
    }
    if (canManage) {
      html += '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
        '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete">' + UI.icon("trash") + "</button>";
    }
    return html + "</div>";
  }

  function render() {
    renderWeek();
    tbody.innerHTML = rows.length ? rows.map(function (row) {
      return "<tr>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.subjectCode) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.subjectName) + "</div></td>" +
        "<td>" + UI.escapeHtml(row.instructorName) + "</td>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(UI.prettyEnum(row.dayOfWeek)) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.startTime) + " – " + UI.escapeHtml(row.endTime) + "</div></td>" +
        "<td>" + UI.escapeHtml(row.section) + "</td>" +
        '<td><div>' + UI.escapeHtml(row.roomCode) + '</div><div class="text-muted-2" style="font-size:.72rem;">' +
        UI.escapeHtml(row.roomName) + "</div></td>" +
        '<td><span class="badge-soft blue">' + UI.escapeHtml(row.enrolledCount) + " students</span></td>" +
        "<td>" + UI.badge(row.status) + "</td>" +
        "<td>" + actions(row) + "</td></tr>";
    }).join("") : Page.emptyRow(8, "No schedules found", "No classes match the current filters.");
    countEl.textContent = rows.length + (rows.length === 1 ? " class section" : " class sections");
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(8);
    weekEl.innerHTML = '<div class="text-center py-4 text-muted-2"><span class="spinner-border spinner-border-sm me-2"></span>Loading timetable...</div>';
    try {
      rows = await api(canManage ? "/schedules" + Page.query(filters()) : "/schedules/my");
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(8, "Unable to load schedules", error.message);
      Page.showError(error);
    }
  }

  async function populateFilters() {
    if (!canManage) return;
    try {
      const results = await Promise.all([Page.subjects(), Page.instructors()]);
      Page.fillSelect(document.getElementById("scheduleSubjectFilter"), results[0], "id", function (s) {
        return s.subjectCode + " — " + s.subjectName;
      }, "All subjects");
      Page.fillSelect(document.getElementById("scheduleInstructorFilter"), results[1], "id", "fullName", "All instructors");
    } catch (error) {
      Page.showError(error);
    }
  }

  async function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("scheduleFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("scheduleId").value = "";
    document.getElementById("scheduleStatus").value = "ACTIVE";
    document.getElementById("scheduleSemester").value = "First Semester";
    document.getElementById("scheduleYear").value = "2026-2027";
    try {
      const results = await Promise.all([Page.subjects(), Page.instructors(), Page.classrooms()]);
      Page.fillSelect(document.getElementById("scheduleSubject"), results[0], "id", function (s) {
        return s.subjectCode + " — " + s.subjectName;
      }, "Select subject", row && row.subjectId);
      Page.fillSelect(document.getElementById("scheduleInstructor"), results[1], "id", "fullName", "Select instructor", row && row.instructorId);
      Page.fillSelect(document.getElementById("scheduleClassroom"), results[2], "id", function (c) {
        return c.roomCode + " — " + c.roomName;
      }, "Select classroom", row && row.classroomId);
    } catch (error) {
      Page.showError(error);
      return;
    }
    if (row) {
      currentId = row.id;
      document.getElementById("scheduleModalTitle").textContent = "Edit schedule";
      document.getElementById("scheduleId").value = row.id;
      UI.fillForm(form, Object.assign({}, row, {
        startTime: String(row.startTime || "").slice(0, 5),
        endTime: String(row.endTime || "").slice(0, 5)
      }));
    } else {
      currentId = null;
      document.getElementById("scheduleModalTitle").textContent = "Add schedule";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  async function openStudents(id) {
    const body = document.getElementById("scheduleStudentsBody");
    const row = rows.find(function (r) { return r.id === id; });
    document.getElementById("scheduleStudentsTitle").textContent = row
      ? "Enrolled students · " + row.subjectCode + " " + row.section : "Enrolled students";
    body.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading...</div>';
    bootstrap.Modal.getOrCreateInstance(document.getElementById("scheduleStudentsModal")).show();
    try {
      const list = await api("/schedules/" + id + "/students");
      body.innerHTML = list.length ? '<div class="table-responsive"><table class="table align-middle">' +
        '<thead><tr><th>Student</th><th>Program</th><th>Year</th><th>Section</th><th>Status</th></tr></thead><tbody>' +
        list.map(function (s) {
          return "<tr><td><div class=\"user-cell\"><div class=\"avatar\">" + UI.initials(s.fullName) + "</div>" +
            '<div><div class="u-name">' + UI.escapeHtml(s.fullName) + "</div>" +
            '<div class="u-sub">' + UI.escapeHtml(s.studentNumber) + " · " + UI.escapeHtml(s.email) + "</div></div></div></td>" +
            "<td>" + UI.escapeHtml(s.program) + "</td><td>" + UI.escapeHtml(s.yearLevel) + "</td>" +
            "<td>" + UI.escapeHtml(s.section) + "</td><td>" + UI.badge(s.status) + "</td></tr>";
        }).join("") + "</tbody></table></div>" : UI.emptyState("No students enrolled", "Students added to this schedule will appear here.");
    } catch (error) {
      body.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  document.getElementById("addScheduleBtn").addEventListener("click", function () { openForm(null); });
  document.getElementById("scheduleSearchBtn").addEventListener("click", load);
  document.getElementById("scheduleResetBtn").addEventListener("click", function () {
    document.getElementById("scheduleSearch").value = "";
    document.getElementById("scheduleDayFilter").value = "";
    document.getElementById("scheduleSubjectFilter").value = "";
    document.getElementById("scheduleInstructorFilter").value = "";
    load();
  });
  document.getElementById("scheduleSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row) return;
    if (action === "students") return openStudents(id);
    if (!canManage) return;
    if (action === "edit") return openForm(row);
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete schedule?",
        message: "Delete " + row.subjectCode + " " + row.section + "? Enrollments, attendance and grades referencing it will block deletion.",
        confirmText: "Delete schedule"
      });
      if (!ok) return;
      try {
        await api("/schedules/" + id, { method: "DELETE" });
        Page.success("Schedule deleted.");
        Page.clearCache("schedules");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("scheduleFormAlert").innerHTML = "";
    if (!form.checkValidity()) { form.classList.add("was-validated"); return; }
    const body = UI.formToObject(form);
    ["subjectId", "instructorId", "classroomId"].forEach(function (key) {
      if (body[key]) body[key] = Number(body[key]);
    });
    if (body.startTime && body.startTime.length === 5) body.startTime = body.startTime + ":00";
    if (body.endTime && body.endTime.length === 5) body.endTime = body.endTime + ":00";
    const save = document.getElementById("scheduleSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/schedules/" + currentId, { method: "PUT", body: body });
        Page.success("Schedule updated.");
      } else {
        await api("/schedules", { method: "POST", body: body });
        Page.success("Schedule created.");
      }
      Page.clearCache("schedules");
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("scheduleFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () {
    populateFilters();
    load();
  });
})();
