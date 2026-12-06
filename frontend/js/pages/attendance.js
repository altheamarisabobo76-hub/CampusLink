/* CampusLink - attendance */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("attendanceTableBody");
  const statsEl = document.getElementById("attendanceStats");
  const countEl = document.getElementById("attendanceCount");
  const canRecord = Page.can(["INSTRUCTOR", "ADMIN", "SYSTEM_ADMIN"]);
  const isStudent = Page.isStudent();
  const recordModalEl = document.getElementById("recordAttendanceModal");
  const editModalEl = document.getElementById("attendanceEditModal");
  let rows = [];
  let summary = { rows: [], totalSessions: 0, overallRate: 0 };

  document.getElementById("attendanceFrom").value = Page.daysAgoIso(30);
  document.getElementById("attendanceTo").value = Page.todayIso();

  if (!canRecord) {
    document.getElementById("recordAttendanceBtn").classList.add("d-none");
  }
  if (isStudent) {
    document.getElementById("attendanceDescription").textContent = "Your attendance record across all enrolled classes.";
    document.getElementById("attendanceFilterBar").classList.add("d-none");
  }
  if (Page.isInstructor()) {
    document.getElementById("attendanceDescription").textContent = "Attendance records for the classes assigned to you.";
  }

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3"><div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") + "</div></div>";
  }

  function renderStats() {
    const totals = { present: 0, absent: 0, late: 0, excused: 0, records: 0 };
    (summary.rows || []).forEach(function (r) {
      totals.present += r.present;
      totals.absent += r.absent;
      totals.late += r.late;
      totals.excused += r.excused;
      totals.records += r.totalRecords;
    });
    const attended = totals.present + totals.late;
    statsEl.innerHTML =
      statCard("Attendance rate", UI.number(summary.overallRate, 1) + "%", "Present + late marks", "attendance", "accent-teal") +
      statCard("Sessions recorded", summary.totalSessions || 0, "Within the selected range", "clock") +
      statCard("Present / late", attended, totals.present + " present · " + totals.late + " late", "check", "accent-amber") +
      statCard("Absences", totals.absent, totals.excused + " excused", "activity", totals.absent ? "accent-rose" : "accent-violet");
  }

  function actions(row) {
    if (!canRecord) return "";
    return '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
      '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete">' + UI.icon("trash") + "</button></div>";
  }

  function render() {
    tbody.innerHTML = rows.length ? rows.map(function (row) {
      return "<tr>" +
        '<td class="text-nowrap">' + UI.fmtDate(row.attendanceDate) + "</td>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.subjectCode) + '</div><div class="text-muted-2" style="font-size:.72rem;">' +
        UI.escapeHtml(row.subjectName) + " · " + UI.escapeHtml(row.section) + "</div></td>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.studentName) + '</div><div class="text-muted-2" style="font-size:.72rem;">' +
        UI.escapeHtml(row.studentNumber) + "</div></td>" +
        "<td>" + UI.badge(row.status) + "</td>" +
        '<td class="text-muted-2" style="font-size:.76rem;">' + UI.escapeHtml(row.remarks || "—") + "</td>" +
        '<td class="text-muted-2" style="font-size:.76rem;">' + UI.escapeHtml(row.recordedBy || "—") + "</td>" +
        "<td>" + actions(row) + "</td></tr>";
    }).join("") : Page.emptyRow(7, "No attendance records", isStudent
      ? "No attendance has been recorded for your classes yet."
      : "Record attendance for a class to get started.");
    countEl.textContent = rows.length + (rows.length === 1 ? " record" : " records");
  }

  function listParams() {
    return {
      from: document.getElementById("attendanceFrom").value,
      to: document.getElementById("attendanceTo").value,
      scheduleId: document.getElementById("attendanceScheduleFilter").value,
      status: document.getElementById("attendanceStatusFilter").value
    };
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(7);
    statsEl.innerHTML = '<div class="col-12 text-center py-3 text-muted-2"><span class="spinner-border spinner-border-sm me-2"></span>Loading attendance...</div>';
    try {
      if (isStudent) {
        rows = await api("/attendance/my");
        summary = await api("/attendance/summary");
      } else {
        const params = listParams();
        const results = await Promise.all([
          api("/attendance" + Page.query(params)),
          api("/attendance/summary" + Page.query({ from: params.from, to: params.to, scheduleId: params.scheduleId }))
        ]);
        const status = params.status;
        rows = status ? results[0].filter(function (r) { return r.status === status; }) : results[0];
        summary = results[1];
      }
      renderStats();
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(7, "Unable to load attendance", error.message);
      statsEl.innerHTML = "";
      Page.showError(error);
    }
  }

  async function loadScheduleFilter() {
    if (isStudent) return;
    try {
      const list = await api(Page.isInstructor() ? "/schedules/my" : "/schedules");
      Page.fillSelect(document.getElementById("attendanceScheduleFilter"), list, "id", function (s) {
        return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " + s.startTime;
      }, "All classes");
    } catch (error) {
      Page.showError(error);
    }
  }

  async function loadRecordSchedules() {
    const select = document.getElementById("recordSchedule");
    const list = await api(Page.isInstructor() ? "/schedules/my" : "/schedules");
    Page.fillSelect(select, list, "id", function (s) {
      return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " + s.startTime + "-" + s.endTime;
    }, "Select a class");
  }

  async function loadRoster() {
    const scheduleId = document.getElementById("recordSchedule").value;
    const date = document.getElementById("recordDate").value;
    const roster = document.getElementById("recordRoster");
    if (!scheduleId || !date) {
      roster.innerHTML = '<div class="text-center text-muted-2 py-4">Select a class and date to load the roster.</div>';
      return;
    }
    roster.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading roster...</div>';
    try {
      const results = await Promise.all([
        api("/schedules/" + scheduleId + "/students"),
        api("/attendance" + Page.query({ scheduleId: scheduleId, from: date, to: date }))
      ]);
      const students = results[0];
      const existing = {};
      results[1].forEach(function (a) { existing[a.studentId] = a; });
      if (!students.length) {
        roster.innerHTML = UI.emptyState("No students enrolled", "Enroll students in this class before recording attendance.");
        return;
      }
      roster.innerHTML = '<div class="table-responsive"><table class="table align-middle"><thead><tr>' +
        "<th>Student</th><th style=\"width:150px;\">Status</th><th>Remarks</th></tr></thead><tbody>" +
        students.map(function (s) {
          const current = existing[s.studentId];
          const status = current ? current.status : "PRESENT";
          const remarks = current && current.remarks ? current.remarks : "";
          return '<tr data-student-id="' + s.studentId + '">' +
            '<td><div class="user-cell"><div class="avatar">' + UI.initials(s.fullName) + "</div>" +
            '<div><div class="u-name">' + UI.escapeHtml(s.fullName) + "</div>" +
            '<div class="u-sub">' + UI.escapeHtml(s.studentNumber) + " · " + UI.escapeHtml(s.section || "") + "</div></div></div></td>" +
            '<td><select class="form-select form-select-sm roster-status">' +
            ["PRESENT", "ABSENT", "LATE", "EXCUSED"].map(function (value) {
              return '<option value="' + value + '"' + (value === status ? " selected" : "") + ">" + UI.prettyEnum(value) + "</option>";
            }).join("") + "</select></td>" +
            '<td><input class="form-control form-control-sm roster-remarks" maxlength="255" value="' + UI.escapeHtml(remarks) + '" placeholder="Optional"></td>' +
            "</tr>";
        }).join("") + "</tbody></table></div>" +
        (results[1].length ? '<div class="form-text">Existing records for this date were pre-filled and will be updated.</div>' : "");
    } catch (error) {
      roster.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  document.getElementById("recordAttendanceBtn").addEventListener("click", async function () {
    document.getElementById("recordAttendanceForm").reset();
    document.getElementById("recordAttendanceAlert").innerHTML = "";
    document.getElementById("recordDate").value = Page.todayIso();
    document.getElementById("recordRoster").innerHTML =
      '<div class="text-center text-muted-2 py-4">Select a class and date to load the roster.</div>';
    bootstrap.Modal.getOrCreateInstance(recordModalEl).show();
    try {
      await loadRecordSchedules();
      const select = document.getElementById("recordSchedule");
      if (select.options.length === 2) select.selectedIndex = 1;
      loadRoster();
    } catch (error) {
      document.getElementById("recordAttendanceAlert").innerHTML =
        '<div class="alert alert-danger py-2 mb-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
    }
  });

  document.getElementById("recordSchedule").addEventListener("change", loadRoster);
  document.getElementById("recordDate").addEventListener("change", loadRoster);
  document.getElementById("markAllPresent").addEventListener("click", function () {
    UI.qsa(".roster-status", document.getElementById("recordRoster")).forEach(function (select) {
      select.value = "PRESENT";
    });
  });

  document.getElementById("recordAttendanceForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const alertEl = document.getElementById("recordAttendanceAlert");
    alertEl.innerHTML = "";
    const scheduleId = Number(document.getElementById("recordSchedule").value);
    const date = document.getElementById("recordDate").value;
    const rowsEls = UI.qsa("#recordRoster tbody tr");
    if (!scheduleId || !date) {
      alertEl.innerHTML = '<div class="alert alert-warning py-2 mb-2" style="font-size:.82rem;">Select a class and date first.</div>';
      return;
    }
    if (!rowsEls.length) {
      alertEl.innerHTML = '<div class="alert alert-warning py-2 mb-2" style="font-size:.82rem;">There are no students to record.</div>';
      return;
    }
    const records = rowsEls.map(function (tr) {
      return {
        studentId: Number(tr.getAttribute("data-student-id")),
        status: tr.querySelector(".roster-status").value,
        remarks: tr.querySelector(".roster-remarks").value.trim() || null
      };
    });
    const save = document.getElementById("recordAttendanceSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      await api("/attendance/bulk", {
        method: "POST",
        body: { scheduleId: scheduleId, attendanceDate: date, records: records }
      });
      Page.success("Attendance saved for " + records.length + " students.");
      bootstrap.Modal.getOrCreateInstance(recordModalEl).hide();
      load();
    } catch (error) {
      alertEl.innerHTML = '<div class="alert alert-danger py-2 mb-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
    } finally {
      UI.setLoading(save, false);
    }
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button || !canRecord) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row) return;
    if (action === "edit") {
      document.getElementById("editAttendanceId").value = row.id;
      document.getElementById("editAttendanceStatus").value = row.status;
      document.getElementById("editAttendanceRemarks").value = row.remarks || "";
      document.getElementById("attendanceEditAlert").innerHTML = "";
      bootstrap.Modal.getOrCreateInstance(editModalEl).show();
    }
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete attendance record?",
        message: "Delete the " + row.status + " record for " + row.studentName + " on " + UI.fmtDate(row.attendanceDate) + "?",
        confirmText: "Delete record"
      });
      if (!ok) return;
      try {
        await api("/attendance/" + id, { method: "DELETE" });
        Page.success("Attendance record deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  document.getElementById("attendanceEditForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const id = Number(document.getElementById("editAttendanceId").value);
    const body = {
      status: document.getElementById("editAttendanceStatus").value,
      remarks: document.getElementById("editAttendanceRemarks").value.trim() || null
    };
    const save = document.getElementById("attendanceEditSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      await api("/attendance/" + id, { method: "PUT", body: body });
      Page.success("Attendance updated.");
      bootstrap.Modal.getOrCreateInstance(editModalEl).hide();
      load();
    } catch (error) {
      document.getElementById("attendanceEditAlert").innerHTML =
        '<div class="alert alert-danger py-2 mb-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
    } finally {
      UI.setLoading(save, false);
    }
  });

  document.getElementById("attendanceSearchBtn").addEventListener("click", load);
  document.getElementById("attendanceResetBtn").addEventListener("click", function () {
    document.getElementById("attendanceFrom").value = Page.daysAgoIso(30);
    document.getElementById("attendanceTo").value = Page.todayIso();
    document.getElementById("attendanceScheduleFilter").value = "";
    document.getElementById("attendanceStatusFilter").value = "";
    load();
  });

  App.initPage(function () {
    loadScheduleFilter();
    load();
  });
})();
