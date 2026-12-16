/* CampusLink - reports, charts and CSV/PDF exports */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const download = window.CampusLink.download;
  const root = document.getElementById("reportsRoot");
  const canView = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  let activeTab = "overview";
  let overview = null;
  let scheduleOptions = [];
  let subjectOptions = [];
  let studentOptions = [];

  function header() {
    return '<div class="d-flex flex-wrap align-items-start justify-content-between gap-2 mb-3">' +
      '<div><h2 class="page-title mb-1">Reports</h2>' +
      '<p class="page-description mb-0">Live academic data from MySQL with charts and downloadable CSV/PDF exports.</p></div>' +
      '<button class="btn btn-light border" id="reportsRefreshBtn" type="button">' + UI.icon("refresh") + " Refresh</button></div>";
  }

  function tabs() {
    const items = [
      ["overview", "Overview", "reports"],
      ["attendance", "Attendance", "attendance"],
      ["grades", "Grades", "grades"],
      ["schedules", "Schedules", "schedules"],
      ["academic", "Academic records", "students"]
    ];
    return '<ul class="nav nav-tabs report-tabs mb-3" id="reportTabs">' + items.map(function (item) {
      return '<li class="nav-item"><button class="nav-link' + (activeTab === item[0] ? " active" : "") +
        '" data-report-tab="' + item[0] + '" type="button">' + UI.icon(item[2]) + " " + item[1] + "</button></li>";
    }).join("") + "</ul>";
  }

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3"><div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") + "</div></div>";
  }

  function section(id, content, hidden) {
    return '<section class="report-section' + (hidden ? " d-none" : "") + '" data-report-section="' + id + '">' + content + "</section>";
  }

  function shell() {
    root.innerHTML = header() + tabs() +
      section("overview",
        '<div class="row g-3 mb-3" id="reportOverviewStats"></div>' +
        '<div class="row g-3 mb-3">' +
        '<div class="col-lg-4"><div class="card-surface h-100"><div class="card-header-flex"><h2>Students by program</h2></div>' +
        '<div class="card-body-pad"><div class="chart-box chart-sm"><canvas id="reportProgramChart"></canvas></div></div></div></div>' +
        '<div class="col-lg-4"><div class="card-surface h-100"><div class="card-header-flex"><h2>Grade distribution</h2></div>' +
        '<div class="card-body-pad"><div class="chart-box chart-sm"><canvas id="reportGradeChart"></canvas></div></div></div></div>' +
        '<div class="col-lg-4"><div class="card-surface h-100"><div class="card-header-flex"><h2>Attendance trend</h2></div>' +
        '<div class="card-body-pad"><div class="chart-box chart-sm"><canvas id="reportAttendanceTrendChart"></canvas></div></div></div></div>' +
        "</div>", activeTab !== "overview") +

      section("attendance",
        '<div class="filter-bar">' +
        '<div class="filter-item"><label class="form-label" for="reportAttFrom">From</label><input class="form-control" id="reportAttFrom" type="date"></div>' +
        '<div class="filter-item"><label class="form-label" for="reportAttTo">To</label><input class="form-control" id="reportAttTo" type="date"></div>' +
        '<div class="filter-item"><label class="form-label" for="reportAttSchedule">Class</label><select class="form-select" id="reportAttSchedule"><option value="">All classes</option></select></div>' +
        '<div class="d-flex gap-2 align-items-end"><button class="btn btn-primary" id="reportAttApply" type="button">Apply</button>' +
        '<button class="btn btn-outline-primary" id="reportAttCsv" type="button">CSV</button>' +
        '<button class="btn btn-outline-danger" id="reportAttPdf" type="button">PDF</button></div></div>' +
        '<div class="row g-3 mb-3" id="reportAttendanceStats"></div>' +
        '<div class="row g-3 mb-3"><div class="col-lg-5"><div class="card-surface h-100"><div class="card-header-flex"><h2>Attendance rate by student</h2></div>' +
        '<div class="card-body-pad"><div class="chart-box"><canvas id="reportAttendanceChart"></canvas></div></div></div></div>' +
        '<div class="col-lg-7"><div class="card-surface h-100"><div class="card-header-flex"><h2>Summary</h2></div><div class="card-body-pad" id="reportAttendanceSummary"></div></div></div></div>' +
        '<div class="table-card"><div class="table-responsive"><table class="table align-middle"><thead><tr>' +
        '<th>Student</th><th class="text-center">Sessions</th><th class="text-center">Present</th><th class="text-center">Absent</th>' +
        '<th class="text-center">Late</th><th class="text-center">Excused</th><th class="text-center">Rate</th></tr></thead>' +
        '<tbody id="reportAttendanceBody"></tbody></table></div></div>', activeTab !== "attendance") +

      section("grades",
        '<div class="filter-bar">' +
        '<div class="filter-item"><label class="form-label" for="reportGradeSemester">Semester</label><select class="form-select" id="reportGradeSemester"><option value="">All semesters</option><option>First Semester</option><option>Second Semester</option><option>Summer</option></select></div>' +
        '<div class="filter-item"><label class="form-label" for="reportGradeYear">Academic year</label><input class="form-control" id="reportGradeYear" placeholder="2026-2027"></div>' +
        '<div class="filter-item"><label class="form-label" for="reportGradeSubject">Subject</label><select class="form-select" id="reportGradeSubject"><option value="">All subjects</option></select></div>' +
        '<div class="d-flex gap-2 align-items-end"><button class="btn btn-primary" id="reportGradeApply" type="button">Apply</button>' +
        '<button class="btn btn-outline-primary" id="reportGradeCsv" type="button">CSV</button>' +
        '<button class="btn btn-outline-danger" id="reportGradePdf" type="button">PDF</button></div></div>' +
        '<div class="row g-3 mb-3" id="reportGradeStats"></div>' +
        '<div class="row g-3 mb-3"><div class="col-lg-5"><div class="card-surface h-100"><div class="card-header-flex"><h2>Subject averages</h2></div>' +
        '<div class="card-body-pad"><div class="chart-box"><canvas id="reportGradeSubjectChart"></canvas></div></div></div></div>' +
        '<div class="col-lg-7"><div class="card-surface h-100"><div class="card-header-flex"><h2>Grade distribution</h2></div>' +
        '<div class="card-body-pad"><div class="chart-box"><canvas id="reportGradeDistributionChart"></canvas></div></div></div></div></div>' +
        '<div class="table-card"><div class="table-responsive"><table class="table align-middle"><thead><tr>' +
        '<th>Student</th><th>Subject</th><th>Section</th><th>Term</th><th class="text-center">Midterm</th><th class="text-center">Final</th>' +
        '<th class="text-center">Rating</th><th>Remarks</th></tr></thead><tbody id="reportGradeBody"></tbody></table></div></div>', activeTab !== "grades") +

      section("schedules",
        '<div class="filter-bar">' +
        '<div class="filter-item"><label class="form-label" for="reportSchSemester">Semester</label><select class="form-select" id="reportSchSemester"><option value="">All semesters</option><option>First Semester</option><option>Second Semester</option><option>Summer</option></select></div>' +
        '<div class="filter-item"><label class="form-label" for="reportSchYear">Academic year</label><input class="form-control" id="reportSchYear" placeholder="2026-2027"></div>' +
        '<div class="filter-item"><label class="form-label" for="reportSchSection">Section</label><input class="form-control" id="reportSchSection" placeholder="BSIT-3A"></div>' +
        '<div class="d-flex gap-2 align-items-end"><button class="btn btn-primary" id="reportSchApply" type="button">Apply</button>' +
        '<button class="btn btn-outline-primary" id="reportSchCsv" type="button">CSV</button>' +
        '<button class="btn btn-outline-danger" id="reportSchPdf" type="button">PDF</button></div></div>' +
        '<div class="table-card"><div class="table-responsive"><table class="table align-middle"><thead><tr>' +
        '<th>Subject</th><th>Instructor</th><th>Day &amp; time</th><th>Section</th><th>Room</th><th>Semester</th>' +
        '<th class="text-center">Enrolled</th><th>Status</th></tr></thead><tbody id="reportSchBody"></tbody></table></div></div>', activeTab !== "schedules") +

      section("academic",
        '<div class="filter-bar">' +
        '<div class="filter-item"><label class="form-label" for="reportAcademicStudent">Student</label><select class="form-select" id="reportAcademicStudent"><option value="">All students</option></select></div>' +
        '<div class="d-flex gap-2 align-items-end"><button class="btn btn-primary" id="reportAcademicApply" type="button">Apply</button>' +
        '<button class="btn btn-outline-primary" id="reportAcademicCsv" type="button">CSV</button>' +
        '<button class="btn btn-outline-danger" id="reportAcademicPdf" type="button">PDF</button></div></div>' +
        '<div id="reportAcademicList"></div>', activeTab !== "academic");

    bindTabs();
    bindActions();
  }

  function bindTabs() {
    UI.qsa("#reportTabs [data-report-tab]").forEach(function (button) {
      button.addEventListener("click", function () {
        activeTab = button.getAttribute("data-report-tab");
        UI.qsa("#reportTabs .nav-link").forEach(function (b) { b.classList.remove("active"); });
        button.classList.add("active");
        UI.qsa("[data-report-section]").forEach(function (el) {
          el.classList.toggle("d-none", el.getAttribute("data-report-section") !== activeTab);
        });
        if (activeTab === "attendance" && !document.getElementById("reportAttendanceBody").dataset.loaded) loadAttendance();
        if (activeTab === "grades" && !document.getElementById("reportGradeBody").dataset.loaded) loadGrades();
        if (activeTab === "schedules" && !document.getElementById("reportSchBody").dataset.loaded) loadSchedules();
        if (activeTab === "academic" && !document.getElementById("reportAcademicList").dataset.loaded) loadAcademic();
      });
    });
  }

  function bindActions() {
    const refresh = document.getElementById("reportsRefreshBtn");
    if (refresh) refresh.addEventListener("click", function () {
      refreshAll();
    });

    document.getElementById("reportAttApply").addEventListener("click", loadAttendance);
    document.getElementById("reportGradeApply").addEventListener("click", loadGrades);
    document.getElementById("reportSchApply").addEventListener("click", loadSchedules);
    document.getElementById("reportAcademicApply").addEventListener("click", loadAcademic);

    document.getElementById("reportAttCsv").addEventListener("click", function () {
      exportReport("attendance", "csv", this);
    });
    document.getElementById("reportAttPdf").addEventListener("click", function () {
      exportReport("attendance", "pdf", this);
    });
    document.getElementById("reportGradeCsv").addEventListener("click", function () {
      exportReport("grades", "csv", this);
    });
    document.getElementById("reportGradePdf").addEventListener("click", function () {
      exportReport("grades", "pdf", this);
    });
    document.getElementById("reportSchCsv").addEventListener("click", function () {
      exportReport("schedules", "csv", this);
    });
    document.getElementById("reportSchPdf").addEventListener("click", function () {
      exportReport("schedules", "pdf", this);
    });
    document.getElementById("reportAcademicCsv").addEventListener("click", function () {
      exportReport("academic-records", "csv", this);
    });
    document.getElementById("reportAcademicPdf").addEventListener("click", function () {
      exportReport("academic-records", "pdf", this);
    });
  }

  async function loadOptions() {
    try {
      const results = await Promise.all([api("/schedules"), Page.subjects(), Page.students()]);
      scheduleOptions = results[0];
      subjectOptions = results[1];
      studentOptions = results[2];
      Page.fillSelect(document.getElementById("reportAttSchedule"), scheduleOptions, "id", function (s) {
        return s.subjectCode + " " + s.section + " · " + UI.prettyEnum(s.dayOfWeek) + " " + s.startTime;
      }, "All classes");
      Page.fillSelect(document.getElementById("reportGradeSubject"), subjectOptions, "id", function (s) {
        return s.subjectCode + " — " + s.subjectName;
      }, "All subjects");
      Page.fillSelect(document.getElementById("reportAcademicStudent"), studentOptions, "id", function (s) {
        return s.studentNumber + " — " + s.fullName;
      }, "All students");
    } catch (error) {
      Page.showError(error);
    }
  }

  async function loadOverview() {
    try {
      overview = await api("/reports/overview");
      document.getElementById("reportOverviewStats").innerHTML =
        statCard("Students", overview.totalStudents, overview.totalInstructors + " instructors", "students") +
        statCard("Enrollments", overview.totalEnrollments, overview.activeSchedules + " active schedules", "enrollments", "accent-teal") +
        statCard("Attendance rate", UI.number(overview.attendanceRate, 1) + "%", "All recorded sessions", "attendance", "accent-amber") +
        statCard("Grade average", UI.number(overview.gradeAverage, 2), "1.00 is highest", "grades", "accent-violet");

      UI.makeChart(document.getElementById("reportProgramChart"), {
        type: "doughnut",
        data: {
          labels: overview.studentsByProgram.map(function (p) { return p.label; }),
          datasets: [{ data: overview.studentsByProgram.map(function (p) { return p.value; }), backgroundColor: UI.chartColors(overview.studentsByProgram.length), borderWidth: 0 }]
        },
        options: { responsive: true, maintainAspectRatio: false, cutout: "62%", plugins: { legend: { position: "bottom", labels: { boxWidth: 10, font: { size: 10 } } } } }
      });

      UI.makeChart(document.getElementById("reportGradeChart"), {
        type: "doughnut",
        data: {
          labels: overview.gradeDistribution.map(function (p) { return p.label; }),
          datasets: [{ data: overview.gradeDistribution.map(function (p) { return p.value; }), backgroundColor: UI.chartColors(overview.gradeDistribution.length), borderWidth: 0 }]
        },
        options: { responsive: true, maintainAspectRatio: false, cutout: "62%", plugins: { legend: { position: "bottom", labels: { boxWidth: 10, font: { size: 10 } } } } }
      });

      const trend = overview.attendanceTrend || [];
      if (trend.length) {
        UI.makeChart(document.getElementById("reportAttendanceTrendChart"), {
          type: "line",
          data: {
            labels: trend.map(function (p) { return p.label; }),
            datasets: [{
              data: trend.map(function (p) { return p.value; }),
              borderColor: "#2563eb", backgroundColor: "rgba(37,99,235,0.12)", fill: true,
              tension: 0.35, pointRadius: 3
            }]
          },
          options: {
            responsive: true, maintainAspectRatio: false,
            plugins: { legend: { display: false } },
            scales: { y: { beginAtZero: true, max: 100, ticks: { callback: function (v) { return v + "%"; } }, grid: { color: "#eef2f7" } }, x: { grid: { display: false } } }
          }
        });
      } else {
        const el = document.getElementById("reportAttendanceTrendChart");
        if (el) el.parentElement.innerHTML = UI.emptyState("No attendance data", "Record attendance to build the trend.");
      }
    } catch (error) {
      Page.showError(error);
    }
  }

  function attendanceParams() {
    return {
      from: document.getElementById("reportAttFrom").value,
      to: document.getElementById("reportAttTo").value,
      scheduleId: document.getElementById("reportAttSchedule").value
    };
  }

  async function loadAttendance() {
    const body = document.getElementById("reportAttendanceBody");
    body.innerHTML = Page.loadingRow(7);
    body.dataset.loaded = "true";
    try {
      const report = await api("/reports/attendance" + Page.query(attendanceParams()));
      const rows = report.rows || [];
      const totals = { present: 0, absent: 0, late: 0, excused: 0 };
      rows.forEach(function (r) {
        totals.present += r.present; totals.absent += r.absent; totals.late += r.late; totals.excused += r.excused;
      });
      document.getElementById("reportAttendanceStats").innerHTML =
        statCard("Overall rate", UI.number(report.overallRate, 1) + "%", "Present + late marks", "attendance", "accent-teal") +
        statCard("Sessions", report.totalSessions, "Within the selected range", "clock") +
        statCard("Students", rows.length, "With attendance records", "students", "accent-amber") +
        statCard("Absences", totals.absent, totals.excused + " excused", "activity", totals.absent ? "accent-rose" : "");

      body.innerHTML = rows.length ? rows.map(function (r) {
        return "<tr><td><div class=\"fw-semibold\">" + UI.escapeHtml(r.studentName) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(r.studentNumber) + "</div></td>" +
          '<td class="text-center">' + r.totalRecords + "</td>" +
          '<td class="text-center">' + r.present + "</td>" +
          '<td class="text-center">' + r.absent + "</td>" +
          '<td class="text-center">' + r.late + "</td>" +
          '<td class="text-center">' + r.excused + "</td>" +
          '<td class="text-center"><span class="badge-soft ' + (r.attendanceRate >= 75 ? "green" : "red") + '">' +
          UI.number(r.attendanceRate, 1) + "%</span></td></tr>";
      }).join("") : Page.emptyRow(7, "No attendance data", "Adjust the date range or class filter.");

      const top = rows.slice().sort(function (a, b) { return b.attendanceRate - a.attendanceRate; }).slice(0, 10);
      UI.makeChart(document.getElementById("reportAttendanceChart"), {
        type: "bar",
        data: {
          labels: top.map(function (r) { return r.studentName.split(" ")[0] + " " + (r.studentName.split(" ")[1] || ""); }),
          datasets: [{ data: top.map(function (r) { return r.attendanceRate; }), backgroundColor: top.map(function (r) { return r.attendanceRate >= 75 ? "#0d9488" : "#ef4444"; }), borderRadius: 6, maxBarThickness: 30 }]
        },
        options: {
          responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } },
          scales: { y: { beginAtZero: true, max: 100, ticks: { callback: function (v) { return v + "%"; } }, grid: { color: "#eef2f7" } }, x: { grid: { display: false } } }
        }
      });

      const counts = [
        { label: "Present", value: totals.present, cls: "green" },
        { label: "Absent", value: totals.absent, cls: "red" },
        { label: "Late", value: totals.late, cls: "amber" },
        { label: "Excused", value: totals.excused, cls: "blue" }
      ];
      document.getElementById("reportAttendanceSummary").innerHTML = counts.map(function (c) {
        return '<div class="list-row"><div class="flex-grow-1">' + c.label + "</div>" +
          '<span class="badge-soft ' + c.cls + '">' + c.value + "</span></div>";
      }).join("");
    } catch (error) {
      body.innerHTML = Page.emptyRow(7, "Unable to load attendance report", error.message);
      Page.showError(error);
    }
  }

  function gradeParams() {
    return {
      semester: document.getElementById("reportGradeSemester").value,
      academicYear: document.getElementById("reportGradeYear").value.trim(),
      subjectId: document.getElementById("reportGradeSubject").value
    };
  }

  async function loadGrades() {
    const body = document.getElementById("reportGradeBody");
    body.innerHTML = Page.loadingRow(8);
    body.dataset.loaded = "true";
    try {
      const report = await api("/reports/grades" + Page.query(gradeParams()));
      const rows = report.rows || [];
      const passed = rows.filter(function (r) { return r.remarks === "PASSED"; }).length;
      const failed = rows.filter(function (r) { return r.remarks === "FAILED"; }).length;
      const incomplete = rows.filter(function (r) { return r.remarks === "INCOMPLETE"; }).length;
      const dropped = rows.filter(function (r) { return r.remarks === "DROPPED"; }).length;
      document.getElementById("reportGradeStats").innerHTML =
        statCard("Grade records", rows.length, "Within the current filters", "grades") +
        statCard("Overall average", UI.number(report.overallAverage, 2), "1.00 is highest", "reports", "accent-teal") +
        statCard("Passed", passed, failed + " failed", "check", "accent-amber") +
        statCard("INC / Dropped", incomplete + dropped, incomplete + " INC · " + dropped + " DRP", "activity",
          (incomplete + dropped) ? "accent-rose" : "accent-violet");

      body.innerHTML = rows.length ? rows.map(function (r) {
        return "<tr><td><div class=\"fw-semibold\">" + UI.escapeHtml(r.studentName) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(r.studentNumber) + "</div></td>" +
          "<td>" + UI.escapeHtml(r.subjectCode) + " — " + UI.escapeHtml(r.subjectName) + "</td>" +
          "<td>" + UI.escapeHtml(r.section || "—") + "</td>" +
          '<td><div style="font-size:.78rem;">' + UI.escapeHtml(r.term) + "</div>" +
          '<div class="text-muted-2" style="font-size:.7rem;">' + UI.escapeHtml(r.semester) + " · " + UI.escapeHtml(r.academicYear) + "</div></td>" +
          '<td class="text-center">' + UI.number(r.midtermGrade, 2) + "</td>" +
          '<td class="text-center">' + UI.number(r.finalGrade, 2) + "</td>" +
          '<td class="text-center fw-bold">' + UI.escapeHtml(r.gradeLabel || UI.number(r.finalRating, 2)) + "</td>" +
          "<td>" + UI.badge(r.remarks) + "</td></tr>";
      }).join("") : Page.emptyRow(8, "No grade records", "Adjust the semester, academic year or subject filters.");

      const subjectAverages = report.subjectAverages || [];
      if (subjectAverages.length) {
        UI.makeChart(document.getElementById("reportGradeSubjectChart"), {
          type: "bar",
          data: {
            labels: subjectAverages.map(function (p) { return p.label; }),
            datasets: [{ data: subjectAverages.map(function (p) { return p.value; }), backgroundColor: "#2563eb", borderRadius: 6, maxBarThickness: 28 }]
          },
          options: {
            indexAxis: "y", responsive: true, maintainAspectRatio: false,
            plugins: { legend: { display: false } },
            scales: { x: { beginAtZero: true, max: 5, grid: { color: "#eef2f7" } }, y: { grid: { display: false } } }
          }
        });
      }
      const dist = overview && overview.gradeDistribution ? overview.gradeDistribution : [];
      UI.makeChart(document.getElementById("reportGradeDistributionChart"), {
        type: "doughnut",
        data: {
          labels: dist.map(function (p) { return p.label; }),
          datasets: [{ data: dist.map(function (p) { return p.value; }), backgroundColor: UI.chartColors(dist.length), borderWidth: 0 }]
        },
        options: { responsive: true, maintainAspectRatio: false, cutout: "60%", plugins: { legend: { position: "bottom", labels: { boxWidth: 10, font: { size: 11 } } } } }
      });
    } catch (error) {
      body.innerHTML = Page.emptyRow(8, "Unable to load grade report", error.message);
      Page.showError(error);
    }
  }

  function scheduleParams() {
    return {
      semester: document.getElementById("reportSchSemester").value,
      academicYear: document.getElementById("reportSchYear").value.trim(),
      section: document.getElementById("reportSchSection").value.trim()
    };
  }

  async function loadSchedules() {
    const body = document.getElementById("reportSchBody");
    body.innerHTML = Page.loadingRow(8);
    body.dataset.loaded = "true";
    try {
      const report = await api("/reports/schedules" + Page.query(scheduleParams()));
      const rows = report.rows || [];
      body.innerHTML = rows.length ? rows.map(function (s) {
        return "<tr><td><div class=\"fw-semibold\">" + UI.escapeHtml(s.subjectCode) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(s.subjectName) + "</div></td>" +
          "<td>" + UI.escapeHtml(s.instructorName) + "</td>" +
          "<td><div>" + UI.escapeHtml(UI.prettyEnum(s.dayOfWeek)) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(s.startTime) + " – " + UI.escapeHtml(s.endTime) + "</div></td>" +
          "<td>" + UI.escapeHtml(s.section) + "</td>" +
          '<td><div>' + UI.escapeHtml(s.roomCode) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(s.roomName) + "</div></td>" +
          "<td>" + UI.escapeHtml(s.semester) + " · " + UI.escapeHtml(s.academicYear) + "</td>" +
          '<td class="text-center"><span class="badge-soft blue">' + s.enrolledCount + "</span></td>" +
          "<td>" + UI.badge(s.status) + "</td></tr>";
      }).join("") : Page.emptyRow(8, "No schedules found", "Adjust the semester, year or section filters.");
    } catch (error) {
      body.innerHTML = Page.emptyRow(8, "Unable to load schedule report", error.message);
      Page.showError(error);
    }
  }

  async function loadAcademic() {
    const list = document.getElementById("reportAcademicList");
    list.innerHTML = '<div class="text-center py-5 text-muted-2"><span class="spinner-border spinner-border-sm me-2"></span>Loading academic records...</div>';
    list.dataset.loaded = "true";
    try {
      const records = await api("/reports/academic-records" + Page.query({
        studentId: document.getElementById("reportAcademicStudent").value
      }));
      list.innerHTML = records.length ? records.map(function (r) {
        const gradeRows = (r.records || []).slice(0, 8).map(function (g) {
          return "<tr><td>" + UI.escapeHtml(g.subjectCode) + " — " + UI.escapeHtml(g.subjectName) + "</td>" +
            "<td>" + UI.escapeHtml(g.semester) + "</td>" +
            '<td class="text-center fw-semibold">' + UI.escapeHtml(g.gradeLabel || UI.number(g.finalRating, 2)) + "</td>" +
            "<td>" + UI.badge(g.remarks) + "</td></tr>";
        }).join("");
        return '<div class="card-surface p-3 mb-3">' +
          '<div class="d-flex flex-wrap align-items-start justify-content-between gap-2 mb-2">' +
          '<div class="user-cell"><div class="avatar avatar-lg">' + UI.initials(r.studentName) + "</div>" +
          '<div><div class="fw-bold">' + UI.escapeHtml(r.studentName) + "</div>" +
          '<div class="text-muted-2" style="font-size:.76rem;">' + UI.escapeHtml(r.studentNumber) + " · " +
          UI.escapeHtml(r.program) + " · Year " + UI.escapeHtml(r.yearLevel) + " " + UI.escapeHtml(r.section || "") + "</div></div></div>" +
          '<div class="d-flex gap-2 flex-wrap">' +
          '<span class="badge-soft blue">GWA ' + UI.number(r.gwa, 2) + "</span>" +
          '<span class="badge-soft green">' + r.passed + " passed</span>" +
          '<span class="badge-soft ' + (r.failed ? "red" : "gray") + '">' + r.failed + " failed</span>" +
          '<span class="badge-soft gray">' + r.subjectsGraded + " subjects</span></div></div>" +
          (gradeRows ? '<div class="table-responsive"><table class="table table-sm align-middle mb-0"><thead><tr><th>Subject</th><th>Semester</th><th class="text-center">Rating</th><th>Remarks</th></tr></thead><tbody>' +
            gradeRows + "</tbody></table></div>" : '<div class="text-muted-2" style="font-size:.82rem;">No grade records yet.</div>') +
          "</div>";
      }).join("") : '<div class="card-surface">' + UI.emptyState("No academic records", "Select a student or wait until grades are posted.") + "</div>";
    } catch (error) {
      list.innerHTML = '<div class="card-surface p-4 text-center text-muted-2">' + UI.escapeHtml(error.message) + "</div>";
      Page.showError(error);
    }
  }

  async function exportReport(type, format, button) {
    let params = {};
    if (type === "attendance") params = attendanceParams();
    if (type === "grades") params = gradeParams();
    if (type === "schedules") params = scheduleParams();
    if (type === "academic-records") params = { studentId: document.getElementById("reportAcademicStudent").value };
    params.format = format;
    UI.setLoading(button, true, "Exporting...");
    try {
      await download("/reports/export/" + type + Page.query(params), "campuslink-" + type + "." + format);
      UI.toast("Export downloaded.", "success");
    } catch (error) {
      Page.showError(error);
    } finally {
      UI.setLoading(button, false);
    }
  }

  function refreshAll() {
    loadOverview();
    if (activeTab === "attendance") loadAttendance();
    if (activeTab === "grades") loadGrades();
    if (activeTab === "schedules") loadSchedules();
    if (activeTab === "academic") loadAcademic();
    UI.toast("Reports refreshed.", "info", 2200);
  }

  App.initPage(async function () {
    if (!canView) {
      root.innerHTML = '<div class="card-surface p-5 text-center">' + UI.icon("lock") +
        "<h3 class=\"mt-2\" style=\"font-size:1.1rem;\">Reports are restricted</h3>" +
        '<p class="text-muted-2 mb-0">Only administrators can access institutional reports.</p></div>';
      return;
    }
    shell();
    document.getElementById("reportAttFrom").value = Page.daysAgoIso(30);
    document.getElementById("reportAttTo").value = Page.todayIso();
    await loadOptions();
    await loadOverview();
  });
})();
