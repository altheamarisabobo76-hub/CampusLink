/* CampusLink - enrollments, enrollment wizard and history */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("enrollmentsTableBody");
  const countEl = document.getElementById("enrollmentsCount");
  const form = document.getElementById("enrollmentForm");
  const modalEl = document.getElementById("enrollmentModal");
  const wizardModal = document.getElementById("enrollWizardModal");
  const canManage = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  const isStudent = Page.isStudent();
  const isInstructor = Page.isInstructor();
  let rows = [];
  let currentId = null;

  const $ = function (id) { return document.getElementById(id); };
  const DAY_ORDER = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];

  const wizardState = {
    step: 1,
    student: null,
    studentResults: [],
    existing: [],
    existingLoaded: false,
    schedules: [],
    schedulesLoaded: false,
    groups: [],
    selected: new Map(),
    year: "",
    semester: "",
    query: ""
  };

  if ($("addEnrollmentIcon")) $("addEnrollmentIcon").innerHTML = UI.icon("plus");
  if (!canManage) $("addEnrollmentBtn").classList.add("d-none");
  if (isStudent) $("enrollmentFilterBar").classList.add("d-none");
  if (isStudent) {
    $("enrollmentDescription").textContent = "The class sections you are currently enrolled in.";
  }
  if (isInstructor) {
    $("enrollmentDescription").textContent = "Students enrolled in the class sections you teach.";
  }

  // ---------------------------------------------------------------------
  // Enrollment table
  // ---------------------------------------------------------------------

  function actions(row) {
    if (!canManage) return "";
    return '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="history" data-id="' + row.id + '" title="Enrollment history">' + UI.icon("clock") + "</button>" +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit assignment">' + UI.icon("edit") + "</button>" +
      '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Remove enrollment">' + UI.icon("trash") + "</button></div>";
  }

  function render() {
    tbody.innerHTML = rows.length ? rows.map(function (row) {
      return "<tr>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.studentName) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.studentNumber) + "</div></td>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.subjectCode) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.subjectName) + " · " + UI.escapeHtml(row.units) + " units</div></td>" +
        "<td><div>" + UI.escapeHtml(UI.prettyEnum(row.dayOfWeek)) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.startTime) + " – " + UI.escapeHtml(row.endTime) + "</div>" +
        '<div class="text-muted-2" style="font-size:.68rem;">' + UI.escapeHtml(row.semester) + " · " + UI.escapeHtml(row.academicYear) + "</div></td>" +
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
          q: $("enrollmentSearch").value.trim(),
          status: $("enrollmentStatusFilter").value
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
    $("enrollmentFormAlert").innerHTML = "";
    form.reset();
    $("enrollmentId").value = "";
    $("enrollmentStatus").value = "ENROLLED";
    try {
      Page.clearCache("students");
      Page.clearCache("schedules");
      const results = await Promise.all([Page.students(true), Page.schedules({}, true)]);
      Page.fillSelect($("enrollmentStudent"), results[0], "id", function (s) {
        return s.studentNumber + " — " + s.fullName + " (" + s.program + ")";
      }, "Select student", row && row.studentId);
      Page.fillSelect($("enrollmentSchedule"), results[1], "id", function (s) {
        return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " +
          s.startTime + "-" + s.endTime + " · " + s.instructorName + " · " + s.semester + " " + s.academicYear;
      }, "Select class schedule", row && row.scheduleId);
    } catch (error) {
      Page.showError(error);
      return;
    }
    if (row) {
      currentId = row.id;
      $("enrollmentModalTitle").textContent = "Edit enrollment";
      $("enrollmentId").value = row.id;
      UI.fillForm(form, row);
    } else {
      currentId = null;
      $("enrollmentModalTitle").textContent = "Add enrollment";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  async function openHistory(row) {
    const body = $("enrollmentHistoryBody");
    $("enrollmentHistoryTitle").textContent = row.studentName;
    $("enrollmentHistorySubtitle").textContent = row.studentNumber + " · enrollment history";
    body.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading history...</div>';
    bootstrap.Modal.getOrCreateInstance($("enrollmentHistoryModal")).show();
    try {
      const list = await api("/enrollments?studentId=" + row.studentId);
      list.sort(function (a, b) { return new Date(b.enrolledAt || 0) - new Date(a.enrolledAt || 0); });
      body.innerHTML = list.length ?
        '<div class="table-responsive"><table class="table align-middle mb-0">' +
        "<thead><tr><th>Subject</th><th>Schedule</th><th>Term</th><th>Status</th><th>Enrolled</th></tr></thead><tbody>" +
        list.map(function (item) {
          return "<tr><td><div class=\"fw-semibold\">" + UI.escapeHtml(item.subjectCode) + "</div>" +
            '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(item.subjectName) + " · " +
            UI.escapeHtml(item.units) + " units</div></td>" +
            "<td><div>" + UI.escapeHtml(UI.prettyEnum(item.dayOfWeek)) + " " + UI.escapeHtml(item.startTime) +
            " – " + UI.escapeHtml(item.endTime) + "</div>" +
            '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(item.section) + " · " +
            UI.escapeHtml(item.roomName) + "</div></td>" +
            "<td>" + UI.escapeHtml(item.semester) + '<div class="text-muted-2" style="font-size:.72rem;">' +
            UI.escapeHtml(item.academicYear) + "</div></td>" +
            "<td>" + UI.badge(item.status) + "</td>" +
            '<td class="text-muted-2" style="font-size:.74rem;">' + UI.fmtDate(item.enrolledAt) + "</td></tr>";
        }).join("") + "</tbody></table></div>" :
        UI.emptyState("No enrollment records", "This student has no enrollment history yet.");
    } catch (error) {
      body.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  // ---------------------------------------------------------------------
  // Enrollment wizard - helpers
  // ---------------------------------------------------------------------

  function minutes(value) {
    const parts = String(value || "00:00").split(":").map(Number);
    return (parts[0] || 0) * 60 + (parts[1] || 0);
  }

  function overlaps(first, second) {
    return first.dayOfWeek === second.dayOfWeek &&
      minutes(first.startTime) < minutes(second.endTime) &&
      minutes(second.startTime) < minutes(first.endTime);
  }

  function sameTerm(first, second) {
    return first.academicYear === second.academicYear && first.semester === second.semester;
  }

  function selectedSchedules() {
    return Array.from(wizardState.selected.values()).sort(function (a, b) {
      const day = DAY_ORDER.indexOf(a.dayOfWeek) - DAY_ORDER.indexOf(b.dayOfWeek);
      return day !== 0 ? day : minutes(a.startTime) - minutes(b.startTime);
    });
  }

  function conflictMessages() {
    const selected = selectedSchedules();
    const messages = [];
    const seen = {};
    function add(message) {
      if (!seen[message]) { seen[message] = true; messages.push(message); }
    }
    for (let i = 0; i < selected.length; i++) {
      for (let j = i + 1; j < selected.length; j++) {
        if (overlaps(selected[i], selected[j])) {
          add(selected[i].subjectCode + " (" + UI.prettyEnum(selected[i].dayOfWeek) + " " +
            selected[i].startTime + "–" + selected[i].endTime + ") overlaps with " +
            selected[j].subjectCode + " (" + UI.prettyEnum(selected[j].dayOfWeek) + " " +
            selected[j].startTime + "–" + selected[j].endTime + ").");
        }
      }
      wizardState.existing.forEach(function (existing) {
        if (!sameTerm(selected[i], existing)) return;
        if (selected[i].subjectId === existing.subjectId) {
          add(selected[i].subjectCode + " is already part of this student's active enrollment this term.");
        } else if (overlaps(selected[i], existing)) {
          add(selected[i].subjectCode + " (" + UI.prettyEnum(selected[i].dayOfWeek) + " " +
            selected[i].startTime + "–" + selected[i].endTime + ") overlaps with the existing class " +
            existing.subjectCode + " (" + UI.prettyEnum(existing.dayOfWeek) + " " +
            existing.startTime + "–" + existing.endTime + ").");
        }
      });
    }
    return messages;
  }

  function setAlert(html) {
    $("enrollWizardAlert").innerHTML = html;
  }

  function clearWizardAlert() {
    $("enrollWizardAlert").innerHTML = "";
  }

  function scrollWizardTop() {
    const body = wizardModal.querySelector(".modal-body");
    if (body) body.scrollTop = 0;
  }

  function updateFooter(conflicts) {
    const messages = conflicts || conflictMessages();
    const next = $("enrollNextBtn");
    if (wizardState.step === 1) {
      next.disabled = !wizardState.student;
    } else if (wizardState.step === 2) {
      next.disabled = wizardState.selected.size === 0 || messages.length > 0 || !wizardState.existingLoaded;
    } else {
      $("enrollConfirmBtn").disabled = wizardState.selected.size === 0 || messages.length > 0;
    }
  }

  function renderStep() {
    document.querySelectorAll("#enrollSteps .enroll-step").forEach(function (el) {
      const step = Number(el.getAttribute("data-step"));
      el.classList.toggle("active", step === wizardState.step);
      el.classList.toggle("done", step < wizardState.step);
    });
    $("enrollStep1").classList.toggle("d-none", wizardState.step !== 1);
    $("enrollStep2").classList.toggle("d-none", wizardState.step !== 2);
    $("enrollStep3").classList.toggle("d-none", wizardState.step !== 3);
    $("enrollBackBtn").classList.toggle("d-none", wizardState.step === 1);
    $("enrollNextBtn").classList.toggle("d-none", wizardState.step === 3);
    $("enrollConfirmBtn").classList.toggle("d-none", wizardState.step !== 3);
    $("enrollNextBtn").textContent = wizardState.step === 2 ? "Review enrollment" : "Continue";
    scrollWizardTop();
    updateFooter();
  }

  function goStep(step) {
    if (step > 1 && !wizardState.student) return;
    if (step === 3 && (wizardState.selected.size === 0 || conflictMessages().length > 0)) return;
    wizardState.step = step;
    if (step === 2) {
      if (!wizardState.schedulesLoaded) loadSchedules();
      renderTermFilters();
      renderSubjectList();
      refreshSelection();
    }
    if (step === 3) renderSummary();
    renderStep();
  }

  // ---------------------------------------------------------------------
  // Step 1 - student search and registration
  // ---------------------------------------------------------------------

  function renderStudentResults(list) {
    const box = $("enrollStudentResults");
    $("enrollStudentResultsCount").textContent = list.length + (list.length === 1 ? " student" : " students");
    if (!list.length) {
      box.innerHTML = UI.emptyState("No student found", "Try another student ID, name, email or register a new account.");
      return;
    }
    box.innerHTML = list.slice(0, 60).map(function (s) {
      const selected = wizardState.student && wizardState.student.id === s.id ? " is-selected" : "";
      return '<button type="button" class="enroll-student-row' + selected + '" data-student-id="' + s.id + '">' +
        '<span class="avatar">' + UI.initials(s.fullName) + "</span>" +
        '<span class="flex-grow-1 min-w-0"><span class="d-block fw-semibold text-truncate" style="font-size:.81rem;">' +
        UI.escapeHtml(s.fullName) + '</span><span class="meta d-block text-truncate">' +
        UI.escapeHtml(s.studentNumber) + " · " + UI.escapeHtml(s.program) + " · Year " +
        UI.escapeHtml(s.yearLevel) + " · " + UI.escapeHtml(s.section || "No section") + "</span></span>" +
        UI.badge(s.enrollmentStatus) + "</button>";
    }).join("") + (list.length > 60
      ? '<div class="enroll-empty" style="border:0;">Showing the first 60 matches. Refine your search to narrow the list.</div>'
      : "");
  }

  async function searchStudents(query) {
    const box = $("enrollStudentResults");
    box.innerHTML = '<div class="text-center py-3"><span class="spinner-border spinner-border-sm me-2"></span>Searching...</div>';
    try {
      const list = await api("/students" + Page.query({ q: query || "" }));
      wizardState.studentResults = list;
      renderStudentResults(list);
    } catch (error) {
      box.innerHTML = '<div class="alert alert-danger mb-0" style="font-size:.8rem;">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  function renderSelectedStudent() {
    const card = $("enrollSelectedStudentCard");
    const s = wizardState.student;
    if (!s) {
      card.innerHTML = '<div class="enroll-empty">No student selected yet.</div>';
      return;
    }
    card.innerHTML =
      '<div class="d-flex align-items-center gap-2 mb-3">' +
      '<div class="avatar avatar-lg">' + UI.initials(s.fullName) + "</div>" +
      '<div class="min-w-0"><div class="fw-bold text-truncate">' + UI.escapeHtml(s.fullName) + "</div>" +
      '<div class="text-muted-2" style="font-size:.74rem;">' + UI.escapeHtml(s.studentNumber) +
      " · @" + UI.escapeHtml(s.username) + "</div>" +
      '<div class="mt-1">' + UI.badge(s.enrollmentStatus) + "</div></div></div>" +
      Page.detailGrid([
        Page.detailItem("Program", UI.escapeHtml(s.program)),
        Page.detailItem("Year level", UI.escapeHtml(s.yearLevel)),
        Page.detailItem("Section", UI.escapeHtml(s.section || "—")),
        Page.detailItem("Email", UI.escapeHtml(s.email)),
        Page.detailItem("Phone", UI.escapeHtml(s.phone || "—")),
        Page.detailItem("Active enrollments", String(wizardState.existing.length))
      ]) +
      (wizardState.existingLoaded
        ? '<div class="alert alert-info py-2 px-3 mt-3 mb-0" style="font-size:.74rem;">' +
          (wizardState.existing.length
            ? "This student already has " + wizardState.existing.length + " active class section(s). Conflicting subjects are blocked in the next step."
            : "This student has no active class sections. All subjects are available.") + "</div>"
        : '<div class="text-muted-2 mt-3" style="font-size:.74rem;"><span class="spinner-border spinner-border-sm me-1"></span>Checking current enrollment...</div>');
  }

  async function loadExisting(studentId) {
    try {
      const list = await api("/enrollments?studentId=" + studentId);
      if (!wizardState.student || wizardState.student.id !== studentId) return;
      wizardState.existing = list.filter(function (e) { return e.status === "ENROLLED"; });
      wizardState.existingLoaded = true;
      renderSelectedStudent();
      if (wizardState.schedulesLoaded) renderSubjectList();
      refreshSelection();
    } catch (error) {
      if (!wizardState.student || wizardState.student.id !== studentId) return;
      wizardState.existing = [];
      wizardState.existingLoaded = true;
      Page.showError(error);
      updateFooter();
    }
  }

  function selectStudent(student) {
    wizardState.student = student;
    wizardState.existing = [];
    wizardState.existingLoaded = false;
    wizardState.selected.clear();
    document.querySelectorAll("#enrollStudentResults .enroll-student-row").forEach(function (row) {
      row.classList.toggle("is-selected", Number(row.getAttribute("data-student-id")) === student.id);
    });
    renderSelectedStudent();
    refreshSelectedSummary();
    updateFooter();
    loadExisting(student.id);
  }

  // ---------------------------------------------------------------------
  // Step 2 - subjects and schedules
  // ---------------------------------------------------------------------

  function renderTermFilters() {
    const yearSelect = $("enrollYearFilter");
    const semesterSelect = $("enrollSemesterFilter");
    const years = Array.from(new Set(wizardState.schedules.map(function (s) { return s.academicYear; }))).sort();
    if (!wizardState.year || years.indexOf(wizardState.year) < 0) {
      const counts = {};
      wizardState.schedules.forEach(function (s) {
        const key = s.academicYear + "|" + s.semester;
        counts[key] = (counts[key] || 0) + 1;
      });
      let best = "";
      let bestCount = -1;
      Object.keys(counts).forEach(function (key) {
        if (counts[key] > bestCount) { best = key; bestCount = counts[key]; }
      });
      const parts = best.split("|");
      wizardState.year = parts[0] || (years[years.length - 1] || "");
      wizardState.semester = parts[1] || "";
    }
    yearSelect.innerHTML = years.map(function (year) {
      return '<option value="' + UI.escapeHtml(year) + '"' +
        (year === wizardState.year ? " selected" : "") + ">" + UI.escapeHtml(year) + "</option>";
    }).join("") || '<option value="">No academic year</option>';
    const semesters = Array.from(new Set(wizardState.schedules
      .filter(function (s) { return s.academicYear === wizardState.year; })
      .map(function (s) { return s.semester; }))).sort();
    if (!wizardState.semester || semesters.indexOf(wizardState.semester) < 0) {
      wizardState.semester = semesters[0] || "";
    }
    semesterSelect.innerHTML = semesters.map(function (semester) {
      return '<option value="' + UI.escapeHtml(semester) + '"' +
        (semester === wizardState.semester ? " selected" : "") + ">" + UI.escapeHtml(semester) + "</option>";
    }).join("") || '<option value="">No semester</option>';
  }

  function optionDisabled(schedule, existing) {
    const full = schedule.classroomCapacity > 0 && schedule.enrolledCount >= schedule.classroomCapacity;
    const clash = existing.some(function (e) { return overlaps(schedule, e); });
    return full || clash;
  }

  function renderSubjectList() {
    const box = $("enrollSubjectList");
    if (!wizardState.student) {
      box.innerHTML = '<div class="enroll-empty">Select a student first.</div>';
      return;
    }
    if (!wizardState.schedulesLoaded) {
      box.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading available subjects...</div>';
      return;
    }
    const year = wizardState.year;
    const semester = wizardState.semester;
    const query = wizardState.query.toLowerCase();
    const existing = wizardState.existing.filter(function (e) {
      return e.academicYear === year && e.semester === semester;
    });
    const existingSubjectIds = new Set(existing.map(function (e) { return e.subjectId; }));
    const schedules = wizardState.schedules.filter(function (s) {
      if (s.academicYear !== year || s.semester !== semester) return false;
      if (!query) return true;
      return [s.subjectCode, s.subjectName, s.instructorName, s.section, s.roomCode, s.roomName]
        .join(" ").toLowerCase().indexOf(query) >= 0;
    });

    const groups = new Map();
    schedules.forEach(function (schedule) {
      if (!groups.has(schedule.subjectId)) {
        groups.set(schedule.subjectId, {
          subjectId: schedule.subjectId,
          subjectCode: schedule.subjectCode,
          subjectName: schedule.subjectName,
          units: schedule.units,
          schedules: [],
          options: []
        });
      }
      const group = groups.get(schedule.subjectId);
      group.schedules.push(schedule);
      group.options.push({ schedule: schedule, disabled: optionDisabled(schedule, existing) });
    });
    wizardState.groups = Array.from(groups.values()).sort(function (a, b) {
      return a.subjectCode.localeCompare(b.subjectCode);
    });
    $("enrollOfferingCount").textContent = wizardState.groups.length + " subjects · " + schedules.length + " class sections";

    if (!wizardState.groups.length) {
      box.innerHTML = UI.emptyState("No subjects match", "Try another academic year, semester or search term.");
      return;
    }

    box.innerHTML = wizardState.groups.map(function (group) {
      const already = existingSubjectIds.has(group.subjectId);
      const selected = wizardState.selected.get(group.subjectId);
      const cards = group.options.map(function (option) {
        const schedule = option.schedule;
        const active = selected && selected.id === schedule.id;
        const full = schedule.classroomCapacity > 0 && schedule.enrolledCount >= schedule.classroomCapacity;
        const clash = existing.some(function (e) { return overlaps(schedule, e); });
        let reason = "";
        if (already) reason = "Already enrolled";
        else if (full) reason = "Class full";
        else if (clash) reason = "Overlaps with a class already enrolled";
        return '<label class="enroll-schedule-option' + (active ? " is-selected" : "") +
          (option.disabled || already ? " is-disabled" : "") + '">' +
          '<input class="form-check-input" type="radio" name="enroll_schedule_' + group.subjectId + '" value="' +
          schedule.id + '"' + (active ? " checked" : "") + (option.disabled || already ? " disabled" : "") + ">" +
          '<span class="flex-grow-1 min-w-0"><span class="sched-main d-block">' +
          UI.escapeHtml(schedule.subjectCode) + " · " + UI.escapeHtml(schedule.section) + " · " +
          UI.escapeHtml(schedule.semester) + " " + UI.escapeHtml(schedule.academicYear) + "</span>" +
          '<span class="sched-meta d-block">' + UI.escapeHtml(schedule.instructorName) + " · " +
          UI.escapeHtml(UI.prettyEnum(schedule.dayOfWeek)) + " " + UI.escapeHtml(schedule.startTime) + "–" +
          UI.escapeHtml(schedule.endTime) + " · " + UI.escapeHtml(schedule.roomName) + " (" +
          UI.escapeHtml(schedule.roomCode) + ")</span>" +
          '<span class="sched-meta d-block">' + UI.escapeHtml(schedule.enrolledCount) + "/" +
          UI.escapeHtml(schedule.classroomCapacity) + " enrolled" + (reason ? " · " + UI.escapeHtml(reason) : "") +
          "</span></span></label>";
      }).join("");
      return '<div class="enroll-subject-card' + (selected ? " is-selected" : "") +
        (already ? " is-disabled" : "") + '" data-subject-id="' + group.subjectId + '">' +
        '<div class="enroll-subject-head">' +
        '<input class="form-check-input" type="checkbox" data-role="subject-toggle" value="' + group.subjectId + '"' +
        (selected ? " checked" : "") + (already ? " disabled" : "") + ">" +
        '<div class="flex-grow-1 min-w-0"><div class="d-flex flex-wrap align-items-center justify-content-between gap-2">' +
        '<div class="enroll-subject-title">' + UI.escapeHtml(group.subjectCode) + " · " +
        UI.escapeHtml(group.subjectName) + "</div>" +
        '<span class="badge-soft blue">' + UI.escapeHtml(group.units) + " units</span></div>" +
        '<div class="enroll-subject-meta">' + group.schedules.length + " class section" +
        (group.schedules.length === 1 ? "" : "s") + (already ? " · already enrolled this term" : "") + "</div>" +
        "</div></div>" +
        '<div class="enroll-schedule-options">' + cards + "</div></div>";
    }).join("");
  }

  function refreshSubjectCard(subjectId) {
    const card = $("enrollSubjectList").querySelector('.enroll-subject-card[data-subject-id="' + subjectId + '"]');
    if (!card) return;
    const selected = wizardState.selected.get(subjectId);
    card.classList.toggle("is-selected", Boolean(selected));
    const toggle = card.querySelector('[data-role="subject-toggle"]');
    if (toggle) toggle.checked = Boolean(selected);
    card.querySelectorAll('input[type="radio"]').forEach(function (radio) {
      const active = selected && Number(radio.value) === selected.id;
      radio.checked = active;
      const label = radio.closest(".enroll-schedule-option");
      if (label) label.classList.toggle("is-selected", Boolean(active));
    });
  }

  function refreshSelectedSummary() {
    const list = selectedSchedules();
    const box = $("enrollSelectedList");
    $("enrollSelectedCount").textContent = list.length;
    if (!list.length) {
      box.innerHTML = '<div class="enroll-empty">No subject selected yet.</div>';
    } else {
      box.innerHTML = list.map(function (schedule) {
        return '<div class="enroll-selected-item"><div class="min-w-0">' +
          '<div class="fw-semibold">' + UI.escapeHtml(schedule.subjectCode) + " · " +
          UI.escapeHtml(schedule.section) + "</div>" +
          '<div class="sub">' + UI.escapeHtml(schedule.subjectName) + " · " + UI.escapeHtml(schedule.units) + " units<br>" +
          UI.escapeHtml(UI.prettyEnum(schedule.dayOfWeek)) + " " + UI.escapeHtml(schedule.startTime) + "–" +
          UI.escapeHtml(schedule.endTime) + " · " + UI.escapeHtml(schedule.roomName) + "<br>" +
          UI.escapeHtml(schedule.instructorName) + "</div></div>" +
          '<button class="btn btn-sm btn-outline-danger btn-icon" type="button" data-remove-subject="' +
          schedule.subjectId + '" title="Remove subject">' + UI.icon("x") + "</button></div>";
      }).join("");
    }
    const units = list.reduce(function (total, schedule) { return total + Number(schedule.units || 0); }, 0);
    $("enrollTotalUnits").textContent = units;
    $("enrollTermLabel").textContent = list.length
      ? list[0].semester + " · " + list[0].academicYear
      : (wizardState.year && wizardState.semester ? wizardState.semester + " · " + wizardState.year : "");
  }

  function renderConflictWarnings(messages) {
    const box = $("enrollConflictWarnings");
    if (!messages.length) {
      box.innerHTML = wizardState.selected.size
        ? '<div class="alert alert-success py-2 px-3 mb-0" style="font-size:.74rem;">No schedule conflicts detected. Ready to review.</div>'
        : "";
      return;
    }
    box.innerHTML = '<div class="alert alert-warning py-2 px-3 mb-0" style="font-size:.76rem;">' +
      "<div class=\"fw-bold mb-1\">Resolve these conflicts before continuing</div><ul class=\"enroll-conflict-list\">" +
      messages.map(function (message) { return "<li>" + UI.escapeHtml(message) + "</li>"; }).join("") +
      "</ul></div>";
  }

  function refreshSelection() {
    const messages = conflictMessages();
    refreshSelectedSummary();
    renderConflictWarnings(messages);
    updateFooter(messages);
  }

  function clearSelectionForTerm() {
    if (!wizardState.selected.size) return;
    wizardState.selected.clear();
    UI.toast("Term changed. Previous subject selection was cleared.", "info", 3200);
  }

  async function loadSchedules() {
    const box = $("enrollSubjectList");
    box.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading available subjects...</div>';
    try {
      wizardState.schedules = await api("/schedules?status=ACTIVE");
      wizardState.schedulesLoaded = true;
      renderTermFilters();
      renderSubjectList();
      refreshSelection();
    } catch (error) {
      box.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
      Page.showError(error);
    }
  }

  // ---------------------------------------------------------------------
  // Step 3 - review and confirm
  // ---------------------------------------------------------------------

  function renderSummary() {
    const box = $("enrollSummary");
    const student = wizardState.student;
    const list = selectedSchedules();
    if (!student || !list.length) {
      box.innerHTML = UI.emptyState("Nothing to review", "Go back and select at least one subject.");
      return;
    }
    const units = list.reduce(function (total, schedule) { return total + Number(schedule.units || 0); }, 0);
    const term = list[0];
    const messages = conflictMessages();
    box.innerHTML =
      '<div class="enroll-summary-hero d-flex flex-wrap align-items-center justify-content-between gap-3 mb-3">' +
      '<div><div class="text-muted-2" style="font-size:.68rem;text-transform:uppercase;letter-spacing:.6px;font-weight:800;">Student information</div>' +
      '<h3 class="mt-1">' + UI.escapeHtml(student.fullName) + "</h3>" +
      '<div class="text-muted-2" style="font-size:.76rem;">' + UI.escapeHtml(student.studentNumber) + " · " +
      UI.escapeHtml(student.program) + " · Year " + UI.escapeHtml(student.yearLevel) + " · " +
      UI.escapeHtml(student.section || "No section") + "</div></div>" +
      '<div class="text-end"><div class="text-muted-2" style="font-size:.68rem;text-transform:uppercase;letter-spacing:.6px;font-weight:800;">Total units</div>' +
      '<div style="font-size:1.5rem;font-weight:800;line-height:1.1;">' + units + "</div>" +
      '<div class="text-muted-2" style="font-size:.72rem;">' + list.length + " subject" + (list.length === 1 ? "" : "s") + "</div></div></div>" +
      '<div class="row g-3 mb-3">' +
      '<div class="col-lg-5"><div class="enroll-card h-100">' + Page.detailGrid([
        Page.detailItem("Academic year", UI.escapeHtml(term.academicYear)),
        Page.detailItem("Semester", UI.escapeHtml(term.semester)),
        Page.detailItem("Enrollment status", UI.badge("ENROLLED")),
        Page.detailItem("Email", UI.escapeHtml(student.email)),
        Page.detailItem("Current active classes", String(wizardState.existing.length)),
        Page.detailItem("Schedule check", messages.length ? UI.badge("CONFLICT") : UI.badge("CLEAR"))
      ]) + "</div></div>" +
      '<div class="col-lg-7"><div class="enroll-card h-100"><h3 class="mb-2">Assigned subjects, instructors and rooms</h3>' +
      '<div class="table-responsive"><table class="table table-sm align-middle mb-0 enroll-summary-table">' +
      "<thead><tr><th>Subject</th><th>Instructor</th><th>Schedule</th><th>Room</th><th>Units</th></tr></thead><tbody>" +
      list.map(function (schedule) {
        return "<tr><td><div class=\"fw-semibold\">" + UI.escapeHtml(schedule.subjectCode) + "</div>" +
          '<div class="text-muted-2" style="font-size:.7rem;">' + UI.escapeHtml(schedule.subjectName) + "</div></td>" +
          "<td>" + UI.escapeHtml(schedule.instructorName) + "</td>" +
          "<td>" + UI.escapeHtml(UI.prettyEnum(schedule.dayOfWeek)) + " " + UI.escapeHtml(schedule.startTime) +
          "–" + UI.escapeHtml(schedule.endTime) + '<div class="text-muted-2" style="font-size:.7rem;">' +
          UI.escapeHtml(schedule.section) + "</div></td>" +
          "<td>" + UI.escapeHtml(schedule.roomName) + '<div class="text-muted-2" style="font-size:.7rem;">' +
          UI.escapeHtml(schedule.roomCode) + "</div></td>" +
          '<td class="fw-semibold">' + UI.escapeHtml(schedule.units) + "</td></tr>";
      }).join("") + "</tbody></table></div></div></div></div>" +
      (messages.length
        ? '<div class="alert alert-danger py-2 px-3 mb-0" style="font-size:.78rem;"><div class="fw-bold mb-1">Enrollment blocked by schedule conflicts</div>' +
          '<ul class="enroll-conflict-list">' + messages.map(function (m) { return "<li>" + UI.escapeHtml(m) + "</li>"; }).join("") + "</ul>" +
          "Go back and adjust the selected subjects before confirming.</div>"
        : '<div class="alert alert-info py-2 px-3 mb-0" style="font-size:.78rem;">Confirming saves all subjects and class schedules together. The student receives a notification and the classes appear immediately in their dashboard and timetable.</div>');
  }

  async function confirmEnrollment() {
    if (!wizardState.student) { goStep(1); return; }
    const messages = conflictMessages();
    if (messages.length) {
      renderConflictWarnings(messages);
      wizardState.step = 2;
      renderStep();
      return;
    }
    if (!wizardState.selected.size) return;
    const button = $("enrollConfirmBtn");
    clearWizardAlert();
    UI.setLoading(button, true, "Enrolling...");
    try {
      const result = await api("/enrollments/bulk", {
        method: "POST",
        body: {
          studentId: wizardState.student.id,
          scheduleIds: selectedSchedules().map(function (schedule) { return schedule.id; }),
          status: "ENROLLED"
        }
      });
      Page.success("Enrollment confirmed — " + result.created + " subject" + (result.created === 1 ? "" : "s") +
        " and " + result.totalUnits + " units assigned to " + result.studentName + ".");
      App.refreshUnread();
      Page.clearCache("schedules");
      bootstrap.Modal.getOrCreateInstance(wizardModal).hide();
      load();
    } catch (error) {
      setAlert('<div class="alert alert-danger mb-3" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>");
      scrollWizardTop();
      Page.showError(error);
    } finally {
      UI.setLoading(button, false);
    }
  }

  // ---------------------------------------------------------------------
  // Wizard lifecycle
  // ---------------------------------------------------------------------

  function resetWizard() {
    wizardState.step = 1;
    wizardState.student = null;
    wizardState.studentResults = [];
    wizardState.existing = [];
    wizardState.existingLoaded = false;
    wizardState.schedules = [];
    wizardState.schedulesLoaded = false;
    wizardState.groups = [];
    wizardState.selected = new Map();
    wizardState.year = "";
    wizardState.semester = "";
    wizardState.query = "";
    $("enrollStudentSearch").value = "";
    $("enrollSubjectSearch").value = "";
    $("enrollStudentResultsCount").textContent = "";
    $("enrollStudentResults").innerHTML = '<div class="enroll-empty">Search for a student to begin.</div>';
    $("enrollSelectedStudentCard").innerHTML = '<div class="enroll-empty">No student selected yet.</div>';
    $("enrollSubjectList").innerHTML = '<div class="enroll-empty">Select a student first.</div>';
    $("enrollSelectedList").innerHTML = '<div class="enroll-empty">No subject selected yet.</div>';
    $("enrollSelectedCount").textContent = "0";
    $("enrollTotalUnits").textContent = "0";
    $("enrollTermLabel").textContent = "";
    $("enrollOfferingCount").textContent = "";
    $("enrollConflictWarnings").innerHTML = "";
    $("enrollWizardAlert").innerHTML = "";
    $("enrollRegisterWrap").classList.add("d-none");
    $("enrollRegisterForm").reset();
    $("enrollRegisterForm").classList.remove("was-validated");
    $("enrollRegisterAlert").innerHTML = "";
    renderStep();
  }

  function openWizard() {
    if (!canManage) return;
    resetWizard();
    Page.clearCache("students");
    Page.clearCache("schedules");
    bootstrap.Modal.getOrCreateInstance(wizardModal).show();
    searchStudents("");
  }

  // ---------------------------------------------------------------------
  // Events
  // ---------------------------------------------------------------------

  $("addEnrollmentBtn").addEventListener("click", openWizard);
  $("enrollStudentSearchBtn").addEventListener("click", function () {
    searchStudents($("enrollStudentSearch").value.trim());
  });
  $("enrollStudentSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); searchStudents(this.value.trim()); }
  });
  $("enrollStudentSearch").addEventListener("input", UI.debounce(function () {
    searchStudents(this.value.trim());
  }, 350));

  $("enrollStudentResults").addEventListener("click", function (event) {
    const row = event.target.closest("[data-student-id]");
    if (!row) return;
    const id = Number(row.getAttribute("data-student-id"));
    const student = wizardState.studentResults.find(function (s) { return s.id === id; });
    if (student) selectStudent(student);
  });

  $("enrollRegisterToggle").addEventListener("click", function () {
    const wrap = $("enrollRegisterWrap");
    wrap.classList.toggle("d-none");
    if (!wrap.classList.contains("d-none")) {
      setTimeout(function () { $("enrollStudentNumber").focus(); }, 80);
    }
  });

  $("enrollRegisterForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const regForm = this;
    Page.clearInvalid(regForm);
    $("enrollRegisterAlert").innerHTML = "";
    if (!regForm.checkValidity()) {
      regForm.classList.add("was-validated");
      return;
    }
    const body = UI.formToObject(regForm);
    body.yearLevel = Number(body.yearLevel);
    body.enrollmentStatus = "ENROLLED";
    body.status = "ACTIVE";
    const button = $("enrollRegisterBtn");
    UI.setLoading(button, true, "Creating...");
    try {
      const student = await api("/students", { method: "POST", body: body });
      Page.clearCache("students");
      Page.success("Student account created and selected.");
      regForm.reset();
      regForm.classList.remove("was-validated");
      $("enrollRegisterWrap").classList.add("d-none");
      selectStudent(student);
      searchStudents("");
    } catch (error) {
      $("enrollRegisterAlert").innerHTML = '<div class="alert alert-danger py-2" style="font-size:.8rem;">' +
        UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(regForm, error);
    } finally {
      UI.setLoading(button, false);
    }
  });

  $("enrollYearFilter").addEventListener("change", function () {
    clearSelectionForTerm();
    wizardState.year = this.value;
    wizardState.semester = "";
    renderTermFilters();
    renderSubjectList();
    refreshSelection();
  });

  $("enrollSemesterFilter").addEventListener("change", function () {
    clearSelectionForTerm();
    wizardState.semester = this.value;
    renderSubjectList();
    refreshSelection();
  });

  $("enrollSubjectSearch").addEventListener("input", UI.debounce(function () {
    wizardState.query = this.value.trim();
    renderSubjectList();
  }, 220));

  $("enrollSubjectList").addEventListener("change", function (event) {
    const card = event.target.closest(".enroll-subject-card");
    if (!card) return;
    const subjectId = Number(card.getAttribute("data-subject-id"));
    const group = wizardState.groups.find(function (g) { return g.subjectId === subjectId; });
    if (!group) return;

    if (event.target.matches('[data-role="subject-toggle"]')) {
      if (event.target.checked) {
        const option = group.options.find(function (o) { return !o.disabled; });
        if (!option) {
          event.target.checked = false;
          UI.toast("No available class section for " + group.subjectCode + ".", "danger", 3600);
          return;
        }
        wizardState.selected.set(subjectId, option.schedule);
      } else {
        wizardState.selected.delete(subjectId);
      }
    } else if (event.target.matches('input[type="radio"]')) {
      const option = group.options.find(function (o) { return o.schedule.id === Number(event.target.value); });
      if (!option || option.disabled) return;
      wizardState.selected.set(subjectId, option.schedule);
    } else {
      return;
    }
    refreshSubjectCard(subjectId);
    refreshSelection();
  });

  $("enrollSelectedList").addEventListener("click", function (event) {
    const button = event.target.closest("[data-remove-subject]");
    if (!button) return;
    const subjectId = Number(button.getAttribute("data-remove-subject"));
    wizardState.selected.delete(subjectId);
    refreshSubjectCard(subjectId);
    refreshSelection();
  });

  $("enrollBackBtn").addEventListener("click", function () {
    if (wizardState.step > 1) goStep(wizardState.step - 1);
  });

  $("enrollNextBtn").addEventListener("click", function () {
    if (wizardState.step === 1) {
      if (!wizardState.student) return;
      goStep(2);
    } else if (wizardState.step === 2) {
      if (!wizardState.selected.size || conflictMessages().length) return;
      goStep(3);
    }
  });

  $("enrollConfirmBtn").addEventListener("click", confirmEnrollment);

  $("enrollmentSearchBtn").addEventListener("click", load);
  $("enrollmentResetBtn").addEventListener("click", function () {
    $("enrollmentSearch").value = "";
    $("enrollmentStatusFilter").value = "";
    load();
  });
  $("enrollmentSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row) return;
    if (action === "history") return openHistory(row);
    if (!canManage) return;
    if (action === "edit") return openForm(row);
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Remove enrollment?",
        message: "Remove " + row.studentName + " from " + row.subjectCode + " " + row.section +
          "? The student will be notified.",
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
    $("enrollmentFormAlert").innerHTML = "";
    if (!form.checkValidity()) { form.classList.add("was-validated"); return; }
    const body = UI.formToObject(form);
    body.studentId = Number(body.studentId);
    body.scheduleId = Number(body.scheduleId);
    const save = $("enrollmentSaveBtn");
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
      $("enrollmentFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(async function () {
    await load();
    if (!canManage) return;
    const params = new URLSearchParams(location.search);
    if (params.get("enroll") === "1") {
      openWizard();
      try {
        history.replaceState({}, "", location.pathname);
      } catch (e) { /* ignore */ }
    }
  });
})();
