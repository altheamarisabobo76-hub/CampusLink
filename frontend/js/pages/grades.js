/* CampusLink - grades */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("gradesTableBody");
  const statsEl = document.getElementById("gradeStats");
  const countEl = document.getElementById("gradesCount");
  const form = document.getElementById("gradeForm");
  const modalEl = document.getElementById("gradeModal");
  const summaryModalEl = document.getElementById("gradeSummaryModal");
  const isStudent = Page.isStudent();
  const canManage = Page.can(["INSTRUCTOR", "ADMIN", "SYSTEM_ADMIN"]);
  const isAdmin = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  let rows = [];
  let currentId = null;
  let scheduleOptions = [];

  if (!canManage) {
    document.getElementById("addGradeBtn").classList.add("d-none");
    document.getElementById("gradeSummaryBtn").classList.add("d-none");
    document.getElementById("gradeDescription").textContent = "Your final ratings and remarks across all enrolled subjects.";
  }
  if (isStudent) {
    document.getElementById("gradeFilterBar").classList.add("d-none");
  }
  if (!isAdmin) {
    document.getElementById("gradeStudentFilterWrap").classList.add("d-none");
  }

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3"><div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") + "</div></div>";
  }

  function rating(value) {
    return value === null || value === undefined ? "—" : UI.number(value, 2);
  }

  function gradeText(row) {
    if (row.gradeLabel) return row.gradeLabel;
    if (row.remarks === "INCOMPLETE") return "INC";
    if (row.remarks === "DROPPED") return "DRP";
    return rating(row.finalRating);
  }

  function renderStats() {
    const passed = rows.filter(function (r) { return r.remarks === "PASSED"; }).length;
    const failed = rows.filter(function (r) { return r.remarks === "FAILED"; }).length;
    const incomplete = rows.filter(function (r) { return r.remarks === "INCOMPLETE"; }).length;
    const dropped = rows.filter(function (r) { return r.remarks === "DROPPED"; }).length;
    let total = 0, count = 0;
    rows.forEach(function (r) {
      if (r.finalRating !== null && r.finalRating !== undefined) {
        total += Number(r.finalRating);
        count += 1;
      }
    });
    const average = count ? (total / count) : null;
    statsEl.innerHTML =
      statCard("Grade records", rows.length, "Within the current filter", "grades") +
      statCard("Average rating", rating(average), "1.00 is highest", "reports", "accent-teal") +
      statCard("Passed", passed, failed + " failed", "check", "accent-amber") +
      statCard("INC / Dropped", incomplete + dropped,
        incomplete + " INC · " + dropped + " DRP", "clock",
        (incomplete + dropped) ? "accent-rose" : "accent-violet");
  }

  function actions(row) {
    if (!canManage) return "";
    return '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
      '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete">' + UI.icon("trash") + "</button></div>";
  }

  function render() {
    tbody.innerHTML = rows.length ? rows.map(function (row) {
      return "<tr>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.studentName) + '</div><div class="text-muted-2" style="font-size:.72rem;">' +
        UI.escapeHtml(row.studentNumber) + "</div></td>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.subjectCode) + '</div><div class="text-muted-2" style="font-size:.72rem;">' +
        UI.escapeHtml(row.subjectName) + "</div></td>" +
        '<td><div>' + UI.escapeHtml(row.section || "—") + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.instructorName || "") + "</div></td>" +
        '<td><div style="font-size:.8rem;">' + UI.escapeHtml(row.term) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.semester) + " · " +
        UI.escapeHtml(row.academicYear) + "</div></td>" +
        '<td class="text-center">' + rating(row.midtermGrade) + "</td>" +
        '<td class="text-center">' + rating(row.finalGrade) + "</td>" +
        '<td class="text-center fw-bold">' + UI.escapeHtml(gradeText(row)) + "</td>" +
        "<td>" + UI.badge(row.remarks) + "</td>" +
        "<td>" + actions(row) + "</td></tr>";
    }).join("") : Page.emptyRow(9, "No grade records found", isStudent
      ? "Grades posted by your instructors will appear here."
      : "Adjust the filters or post a new grade.");
    countEl.textContent = rows.length + (rows.length === 1 ? " grade record" : " grade records");
  }

  function filters() {
    return {
      studentId: document.getElementById("gradeStudentFilter").value,
      scheduleId: document.getElementById("gradeScheduleFilter").value,
      semester: document.getElementById("gradeSemesterFilter").value,
      academicYear: document.getElementById("gradeYearFilter").value.trim(),
      remarks: document.getElementById("gradeRemarksFilter").value
    };
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(9);
    try {
      rows = isStudent ? await api("/grades/my") : await api("/grades" + Page.query(filters()));
      renderStats();
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(9, "Unable to load grades", error.message);
      statsEl.innerHTML = "";
      Page.showError(error);
    }
  }

  async function loadFilters() {
    if (!canManage) return;
    try {
      const list = await api(Page.isInstructor() ? "/schedules/my" : "/schedules");
      scheduleOptions = list;
      Page.fillSelect(document.getElementById("gradeScheduleFilter"), list, "id", function (s) {
        return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " + s.startTime;
      }, "All classes");
      if (isAdmin) {
        const students = await Page.students();
        Page.fillSelect(document.getElementById("gradeStudentFilter"), students, "id", function (s) {
          return s.studentNumber + " — " + s.fullName;
        }, "All students");
      }
    } catch (error) {
      Page.showError(error);
    }
  }

  function applyStatusMode() {
    const status = document.getElementById("gradeStatus").value;
    const special = status === "INCOMPLETE" || status === "DROPPED";
    const midterm = document.getElementById("gradeMidterm");
    const finals = document.getElementById("gradeFinal");
    midterm.disabled = special;
    finals.disabled = special;
    midterm.required = !special;
    finals.required = !special;
    document.getElementById("gradeStatusHelp").textContent = special
      ? (status === "INCOMPLETE"
        ? "The student receives INC with no numeric rating. Midterm and final grades are not required."
        : "The student receives DRP and is removed from the active class roster. Midterm and final grades are not required.")
      : "Enter midterm and final grades to compute the rating.";
    computePreview();
  }

  function computePreview() {
    const status = document.getElementById("gradeStatus").value;
    const el = document.getElementById("gradeComputed");
    if (status === "INCOMPLETE") { el.textContent = "INC — Incomplete"; return; }
    if (status === "DROPPED") { el.textContent = "DRP — Dropped"; return; }
    const midterm = Number(document.getElementById("gradeMidterm").value);
    const finals = Number(document.getElementById("gradeFinal").value);
    if (!midterm || !finals) { el.textContent = "—"; return; }
    const value = midterm * 0.4 + finals * 0.6;
    const rounded = Math.round(value * 100) / 100;
    el.textContent = rounded.toFixed(2) + (rounded <= 3 ? " · Passed" : " · Failed");
  }

  async function loadEnrolledStudents(scheduleId, selectedId) {
    const studentSelect = document.getElementById("gradeStudent");
    if (!scheduleId) {
      studentSelect.innerHTML = '<option value="">Select a class first</option>';
      studentSelect.disabled = true;
      return;
    }
    studentSelect.disabled = true;
    studentSelect.innerHTML = '<option value="">Loading students...</option>';
    try {
      const students = await api("/schedules/" + scheduleId + "/students");
      studentSelect.innerHTML = students.length ? '<option value="">Select student</option>' + students.map(function (s) {
        return '<option value="' + s.studentId + '"' + (String(s.studentId) === String(selectedId) ? " selected" : "") + ">" +
          UI.escapeHtml(s.studentNumber + " — " + s.fullName) + "</option>";
      }).join("") : '<option value="">No students enrolled</option>';
      studentSelect.disabled = !students.length;
      document.getElementById("gradeStudentHelp").textContent = students.length
        ? students.length + " enrolled student(s) available for this class."
        : "Enroll students in this class before posting grades.";
    } catch (error) {
      studentSelect.innerHTML = '<option value="">Unable to load students</option>';
      Page.showError(error);
    }
  }

  async function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("gradeFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("gradeId").value = "";
    document.getElementById("gradeTerm").value = "Final";
    document.getElementById("gradeSemester").value = "First Semester";
    document.getElementById("gradeYear").value = "2026-2027";
    document.getElementById("gradeStatus").value = "NUMERIC";
    document.getElementById("gradeComputed").textContent = "—";

    const list = scheduleOptions.length ? scheduleOptions
      : await api(Page.isInstructor() ? "/schedules/my" : "/schedules");
    scheduleOptions = list;
    Page.fillSelect(document.getElementById("gradeSchedule"), list, "id", function (s) {
      return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " + s.startTime + "-" + s.endTime;
    }, "Select class", row && row.scheduleId);

    if (row) {
      currentId = row.id;
      document.getElementById("gradeModalTitle").textContent = "Update grade";
      document.getElementById("gradeId").value = row.id;
      document.getElementById("gradeTerm").value = row.term;
      document.getElementById("gradeSemester").value = row.semester;
      document.getElementById("gradeYear").value = row.academicYear;
      document.getElementById("gradeMidterm").value = row.midtermGrade;
      document.getElementById("gradeFinal").value = row.finalGrade;
      document.getElementById("gradeStatus").value =
        row.remarks === "INCOMPLETE" || row.remarks === "DROPPED" ? row.remarks : "NUMERIC";
      document.getElementById("gradeSchedule").disabled = true;
      await loadEnrolledStudents(row.scheduleId, row.studentId);
      document.getElementById("gradeStudent").disabled = true;
      document.getElementById("gradeStudentHelp").textContent = "Student and class cannot be changed on an existing grade.";
    } else {
      currentId = null;
      document.getElementById("gradeModalTitle").textContent = "Post grade";
      document.getElementById("gradeSchedule").disabled = false;
      await loadEnrolledStudents("", "");
    }
    applyStatusMode();
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  async function openSummary() {
    const body = document.getElementById("gradeSummaryBody");
    body.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading summary...</div>';
    bootstrap.Modal.getOrCreateInstance(summaryModalEl).show();
    try {
      const summary = await api("/grades/summary");
      body.innerHTML = summary.length ? '<div class="table-responsive"><table class="table align-middle mb-0">' +
        '<thead><tr><th>Student</th><th class="text-center">Subjects graded</th><th class="text-center">Average</th><th>Remarks</th></tr></thead><tbody>' +
        summary.map(function (r) {
          return '<tr><td><div class="fw-semibold">' + UI.escapeHtml(r.studentName) + "</div>" +
            '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(r.studentNumber) + "</div></td>" +
            '<td class="text-center">' + UI.escapeHtml(r.subjectsGraded) + "</td>" +
            '<td class="text-center fw-bold">' + rating(r.averageRating) + "</td>" +
            "<td>" + UI.badge(r.remarks) + "</td></tr>";
        }).join("") + "</tbody></table></div>"
        : UI.emptyState("No grade summary", "Post grades to see per-student averages.");
    } catch (error) {
      body.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  document.getElementById("addGradeBtn").addEventListener("click", function () {
    openForm(null).catch(Page.showError);
  });
  document.getElementById("gradeSummaryBtn").addEventListener("click", openSummary);

  document.getElementById("gradeSchedule").addEventListener("change", function () {
    if (!currentId) loadEnrolledStudents(this.value, "");
  });
  document.getElementById("gradeMidterm").addEventListener("input", computePreview);
  document.getElementById("gradeFinal").addEventListener("input", computePreview);
  document.getElementById("gradeStatus").addEventListener("change", applyStatusMode);

  document.getElementById("gradeSearchBtn").addEventListener("click", load);
  document.getElementById("gradeResetBtn").addEventListener("click", function () {
    document.getElementById("gradeStudentFilter").value = "";
    document.getElementById("gradeScheduleFilter").value = "";
    document.getElementById("gradeSemesterFilter").value = "";
    document.getElementById("gradeYearFilter").value = "";
    document.getElementById("gradeRemarksFilter").value = "";
    load();
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button || !canManage) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row) return;
    if (action === "edit") return openForm(row).catch(Page.showError);
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete grade record?",
        message: "Delete the grade for " + row.studentName + " in " + row.subjectCode + "? This cannot be undone.",
        confirmText: "Delete grade"
      });
      if (!ok) return;
      try {
        await api("/grades/" + id, { method: "DELETE" });
        Page.success("Grade record deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("gradeFormAlert").innerHTML = "";
    if (!form.checkValidity()) {
      form.classList.add("was-validated");
      return;
    }
    const status = document.getElementById("gradeStatus").value;
    const special = status === "INCOMPLETE" || status === "DROPPED";
    const body = {
      scheduleId: Number(document.getElementById("gradeSchedule").value),
      studentId: Number(document.getElementById("gradeStudent").value),
      term: document.getElementById("gradeTerm").value.trim(),
      semester: document.getElementById("gradeSemester").value,
      academicYear: document.getElementById("gradeYear").value.trim(),
      remarks: special ? status : null
    };
    if (!special) {
      body.midtermGrade = Number(document.getElementById("gradeMidterm").value);
      body.finalGrade = Number(document.getElementById("gradeFinal").value);
    }
    if (!body.scheduleId || !body.studentId) {
      document.getElementById("gradeFormAlert").innerHTML =
        '<div class="alert alert-warning py-2" style="font-size:.82rem;">Select a class and an enrolled student.</div>';
      return;
    }
    const save = document.getElementById("gradeSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/grades/" + currentId, { method: "PUT", body: body });
        Page.success("Grade updated.");
      } else {
        await api("/grades", { method: "POST", body: body });
        Page.success("Grade posted.");
      }
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("gradeFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () {
    loadFilters();
    load();
  });
})();
