/* CampusLink - role-aware dashboard */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const root = document.getElementById("dashboardRoot");

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3">' +
      '<div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") +
      "</div></div>";
  }

  function card(title, body, extraClass) {
    return '<div class="card-surface h-100 ' + (extraClass || "") + '">' +
      '<div class="card-header-flex"><h2>' + UI.escapeHtml(title) + "</h2></div>" +
      '<div class="card-body-pad">' + body + "</div></div>";
  }

  function scheduleList(items, emptyText) {
    if (!items || !items.length) {
      return '<div class="empty-state py-4">' + UI.icon("clock") +
        "<h4>Nothing scheduled</h4><p>" + UI.escapeHtml(emptyText || "No classes for today.") + "</p></div>";
    }
    return items.map(function (s) {
      return '<div class="list-row">' +
        '<div class="stat-icon mb-0" style="width:38px;height:38px;border-radius:10px;">' + UI.icon("clock") + "</div>" +
        '<div class="flex-grow-1 min-w-0"><div class="fw-semibold text-truncate">' + UI.escapeHtml(s.subjectCode) + " · " +
        UI.escapeHtml(s.subjectName) + "</div>" +
        '<div class="meta">' + UI.escapeHtml(s.startTime) + " – " + UI.escapeHtml(s.endTime) + " · " +
        UI.escapeHtml(s.section) + " · " + UI.escapeHtml(s.roomCode || "") + "</div></div>" +
        '<span class="badge-soft blue">' + UI.escapeHtml(UI.prettyEnum(s.dayOfWeek)) + "</span></div>";
    }).join("");
  }

  function gradeList(items) {
    if (!items || !items.length) {
      return '<div class="empty-state py-4">' + UI.icon("grades") + "<h4>No grades yet</h4><p>Grades appear once posted.</p></div>";
    }
    return '<div class="table-responsive"><table class="table table-sm mb-0">' +
      '<thead><tr><th>Subject</th><th>Section</th><th>Rating</th><th>Remarks</th></tr></thead><tbody>' +
      items.map(function (g) {
        return "<tr><td><div class=\"fw-semibold\">" + UI.escapeHtml(g.subjectCode) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(g.subjectName) + "</div></td>" +
          "<td>" + UI.escapeHtml(g.section || "—") + "</td>" +
          '<td class="fw-semibold">' + UI.escapeHtml(g.gradeLabel || g.finalRating || "—") + "</td>" +
          "<td>" + UI.badge(g.remarks) + "</td></tr>";
      }).join("") + "</tbody></table></div>";
  }

  function announcementList(items) {
    if (!items || !items.length) {
      return '<div class="empty-state py-4">' + UI.icon("announcements") + "<h4>No announcements</h4><p>You are all caught up.</p></div>";
    }
    return items.slice(0, 5).map(function (a) {
      return '<div class="announcement-card card-surface mb-2 p-3 priority-' + UI.escapeHtml(a.priority) + '">' +
        '<div class="d-flex align-items-start justify-content-between gap-2">' +
        '<div class="fw-semibold">' + UI.escapeHtml(a.title) + "</div>" + UI.badge(a.priority) + "</div>" +
        '<div class="text-muted-2 mt-1" style="font-size:.78rem;line-height:1.45;">' +
        UI.escapeHtml(String(a.content || "").slice(0, 150)) + (String(a.content || "").length > 150 ? "…" : "") + "</div>" +
        '<div class="meta mt-2" style="font-size:.7rem;color:#94a3b8;">' + UI.escapeHtml(a.authorName || "") +
        " · " + UI.relativeTime(a.publishedAt || a.createdAt) + "</div></div>";
    }).join("");
  }

  function notificationList(items) {
    if (!items || !items.length) {
      return '<div class="empty-state py-4">' + UI.icon("notifications") + "<h4>No notifications</h4><p>New alerts will show up here.</p></div>";
    }
    return items.slice(0, 6).map(function (n) {
      return '<div class="list-row">' +
        '<div style="width:8px;height:8px;border-radius:50%;flex:none;background:' + (n.read ? "#cbd5e1" : "#ef4444") + ';"></div>' +
        '<div class="flex-grow-1 min-w-0"><div class="fw-semibold" style="font-size:.83rem;">' + UI.escapeHtml(n.title) + "</div>" +
        '<div class="meta text-truncate">' + UI.escapeHtml(n.message) + "</div></div>" +
        '<span class="meta" style="white-space:nowrap;">' + UI.relativeTime(n.createdAt) + "</span></div>";
    }).join("");
  }

  function activityList(items) {
    if (!items || !items.length) {
      return '<div class="empty-state py-4">' + UI.icon("activity") + "<h4>No activity</h4><p>System activity will be listed here.</p></div>";
    }
    return items.slice(0, 8).map(function (a) {
      return '<div class="list-row">' +
        '<div class="avatar">' + UI.initials(a.fullName) + "</div>" +
        '<div class="flex-grow-1 min-w-0"><div class="fw-semibold text-truncate" style="font-size:.82rem;">' +
        UI.escapeHtml(a.fullName) + " · " + UI.escapeHtml(UI.prettyEnum(a.action)) + "</div>" +
        '<div class="meta text-truncate">' + UI.escapeHtml(a.description || a.entityType || "") + "</div></div>" +
        '<span class="meta" style="white-space:nowrap;">' + UI.relativeTime(a.createdAt) + "</span></div>";
    }).join("");
  }

  function lineChartConfig(labels, values, label, color) {
    return {
      type: "line",
      data: {
        labels: labels,
        datasets: [{
          label: label,
          data: values,
          borderColor: color || "#2563eb",
          backgroundColor: "rgba(37,99,235,0.12)",
          fill: true,
          tension: 0.35,
          pointRadius: 3,
          pointBackgroundColor: color || "#2563eb"
        }]
      },
      options: {
        responsive: true, maintainAspectRatio: false,
        plugins: { legend: { display: false } },
        scales: {
          y: { beginAtZero: true, max: 100, ticks: { callback: function (v) { return v + "%"; } }, grid: { color: "#eef2f7" } },
          x: { grid: { display: false } }
        }
      }
    };
  }

  function doughnutConfig(labels, values) {
    return {
      type: "doughnut",
      data: { labels: labels, datasets: [{ data: values, backgroundColor: UI.chartColors(labels.length), borderWidth: 0 }] },
      options: {
        responsive: true, maintainAspectRatio: false, cutout: "62%",
        plugins: { legend: { position: "bottom", labels: { boxWidth: 10, font: { size: 11 } } } }
      }
    };
  }

  function barConfig(labels, values, color) {
    return {
      type: "bar",
      data: { labels: labels, datasets: [{ data: values, backgroundColor: color || "#0d9488", borderRadius: 6, maxBarThickness: 42 }] },
      options: {
        responsive: true, maintainAspectRatio: false,
        plugins: { legend: { display: false } },
        scales: { y: { beginAtZero: true, grid: { color: "#eef2f7" } }, x: { grid: { display: false } } }
      }
    };
  }

  function greeting(user) {
    const hour = new Date().getHours();
    const part = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
    return part + ", " + String(user.fullName || user.username).split(" ")[0] + "!";
  }

  function enrolledSubjectsTable(items) {
    if (!items || !items.length) {
      return '<div class="empty-state py-4">' + UI.icon("enrollments") +
        "<h4>No enrolled subjects</h4><p>Subjects assigned by the registrar will appear here.</p></div>";
    }
    const seen = {};
    const unique = items.filter(function (s) {
      const key = s.subjectId || s.subjectCode;
      if (seen[key]) return false;
      seen[key] = true;
      return true;
    });
    return '<div class="table-responsive"><table class="table align-middle mb-0">' +
      "<thead><tr><th>Subject</th><th>Instructor</th><th>Day &amp; time</th><th>Room</th><th>Section</th><th>Term</th><th>Status</th></tr></thead><tbody>" +
      unique.map(function (s) {
        return "<tr><td><div class=\"fw-semibold\">" + UI.escapeHtml(s.subjectCode) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(s.subjectName) + " · " +
          UI.escapeHtml(s.units || 0) + " units</div></td>" +
          "<td>" + UI.escapeHtml(s.instructorName || "—") + "</td>" +
          "<td>" + UI.escapeHtml(UI.prettyEnum(s.dayOfWeek)) + " " + UI.escapeHtml(s.startTime) +
          "–" + UI.escapeHtml(s.endTime) + "</td>" +
          "<td>" + UI.escapeHtml(s.roomName || s.roomCode || "—") + "</td>" +
          "<td>" + UI.escapeHtml(s.section || "—") + "</td>" +
          "<td>" + UI.escapeHtml(s.semester || "—") + '<div class="text-muted-2" style="font-size:.72rem;">' +
          UI.escapeHtml(s.academicYear || "") + "</div></td>" +
          "<td>" + UI.badge("ENROLLED") + "</td></tr>";
      }).join("") + "</tbody></table></div>";
  }

  function renderStudent(user, data) {
    const chartData = [data.presentCount, data.absentCount, data.lateCount, data.excusedCount];
    root.innerHTML =
      '<div class="d-flex flex-wrap align-items-end justify-content-between gap-2 mb-3">' +
      '<div><h2 class="page-title mb-1">' + UI.escapeHtml(greeting(user)) + "</h2>" +
      '<p class="page-description mb-0">' + UI.escapeHtml(data.profile ? data.profile.program + " · Year " + data.profile.yearLevel + " · " + (data.profile.section || "No section") : "") + "</p></div>" +
      '<a class="btn btn-outline-primary btn-sm" href="/pages/schedules.html">View my schedule</a></div>' +
      '<div class="row g-3 mb-3">' +
      statCard("Enrolled subjects", data.enrolledSubjects, "This semester", "subjects") +
      statCard("Attendance rate", UI.number(data.attendanceRate, 1) + "%", "Present + late marks", "attendance", "accent-teal") +
      statCard("General weighted average", data.gwa || "—", "1.00 is highest", "grades", "accent-amber") +
      statCard("Unread notifications", data.unreadNotifications, "Tap the bell to review", "notifications", "accent-rose") +
      "</div>" +
      '<div class="row g-3 mb-3">' +
      '<div class="col-lg-7">' + card("Attendance breakdown",
        '<div class="chart-box"><canvas id="attendanceChart"></canvas></div>') + "</div>" +
      '<div class="col-lg-5">' + card("Today's schedule", scheduleList(data.todaySchedule, "No classes today. Enjoy your break.")) + "</div>" +
      "</div>" +
      '<div class="row g-3 mb-3">' +
      '<div class="col-12">' + card("Enrolled subjects", enrolledSubjectsTable(data.weeklySchedule)) + "</div>" +
      "</div>" +
      '<div class="row g-3 mb-3">' +
      '<div class="col-lg-7">' + card("Recent grades", gradeList(data.recentGrades)) + "</div>" +
      '<div class="col-lg-5">' + card("Latest announcements", announcementList(data.announcements)) + "</div>" +
      "</div>" +
      '<div class="row g-3">' +
      '<div class="col-lg-7">' + card("Weekly timetable", weeklySchedule(data.weeklySchedule)) + "</div>" +
      '<div class="col-lg-5">' + card("Recent notifications", notificationList(data.notifications)) + "</div>" +
      "</div>";

    UI.makeChart(document.getElementById("attendanceChart"), doughnutConfig(
      ["Present", "Absent", "Late", "Excused"], chartData));
  }

  function weeklySchedule(items) {
    if (!items || !items.length) {
      return '<div class="empty-state py-4">' + UI.icon("schedules") + "<h4>No schedule</h4><p>Your enrolled classes will appear here.</p></div>";
    }
    const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
    return '<div class="table-responsive"><div class="week-grid">' + days.map(function (day) {
      const dayItems = items.filter(function (s) { return s.dayOfWeek === day; });
      return '<div class="week-col"><h6>' + UI.escapeHtml(UI.prettyEnum(day).slice(0, 3)) + "</h6>" +
        (dayItems.length ? dayItems.map(function (s) {
          return '<div class="week-item" title="' + UI.escapeHtml((s.subjectName || "") + " · " +
            (s.instructorName || "") + " · " + (s.semester || "") + " " + (s.academicYear || "")) + '">' +
            '<div class="wa-subject">' + UI.escapeHtml(s.subjectCode) + "</div>" +
            '<div class="wa-meta text-truncate">' + UI.escapeHtml(s.subjectName || "") + "</div>" +
            '<div class="wa-meta">' + UI.escapeHtml(s.startTime) + "–" + UI.escapeHtml(s.endTime) + "</div>" +
            '<div class="wa-meta">' + UI.escapeHtml(s.section) + " · " + UI.escapeHtml(s.roomCode || "") + "</div>" +
            '<div class="wa-meta text-truncate">' + UI.escapeHtml(s.instructorName || "") + "</div></div>";
        }).join("") : '<div class="text-muted-2 text-center" style="font-size:.7rem;padding-top:1rem;">—</div>') +
        "</div>";
    }).join("") + "</div></div>";
  }

  function renderInstructor(user, data) {
    const trend = data.attendanceTrend || [];
    root.innerHTML =
      '<div class="d-flex flex-wrap align-items-end justify-content-between gap-2 mb-3">' +
      '<div><h2 class="page-title mb-1">' + UI.escapeHtml(greeting(user)) + "</h2>" +
      '<p class="page-description mb-0">' + UI.escapeHtml(data.profile ? data.profile.department + " · " + (data.profile.position || "Instructor") : "") + "</p></div>" +
      '<div class="d-flex gap-2"><a class="btn btn-outline-primary btn-sm" href="/pages/attendance.html">Record attendance</a>' +
      '<a class="btn btn-primary btn-sm" href="/pages/grades.html">Post grades</a></div></div>' +
      '<div class="row g-3 mb-3">' +
      statCard("Assigned classes", data.assignedClasses, "Active class sections", "schedules") +
      statCard("Students handled", data.totalStudents, "Across your classes", "students", "accent-teal") +
      statCard("Today's classes", data.todayClasses, UI.prettyEnum(new Date().toLocaleDateString("en-US", { weekday: "long" })), "clock", "accent-amber") +
      statCard("Attendance records", data.attendanceRecorded, "Submitted by you", "attendance", "accent-violet") +
      "</div>" +
      '<div class="row g-3 mb-3">' +
      '<div class="col-lg-7">' + card("Attendance trend (last 7 sessions)",
        '<div class="chart-box"><canvas id="trendChart"></canvas></div>') + "</div>" +
      '<div class="col-lg-5">' + card("Today's classes", scheduleList(data.todaySchedule, "No classes scheduled today.")) + "</div>" +
      "</div>" +
      '<div class="row g-3">' +
      '<div class="col-lg-7">' + card("Recently posted grades", gradeList(data.recentGrades)) + "</div>" +
      '<div class="col-lg-5">' + card("Announcements", announcementList(data.announcements)) + "</div>" +
      "</div>";

    if (trend.length) {
      UI.makeChart(document.getElementById("trendChart"), lineChartConfig(
        trend.map(function (p) { return p.label; }),
        trend.map(function (p) { return p.value; }),
        "Attendance rate", "#0d9488"));
    } else {
      const box = document.getElementById("trendChart");
      if (box) box.parentElement.innerHTML = UI.emptyState("No attendance data", "Record attendance to see the trend.");
    }
  }

  function renderAdmin(user, data) {
    root.innerHTML =
      '<div class="d-flex flex-wrap align-items-end justify-content-between gap-2 mb-3">' +
      '<div><h2 class="page-title mb-1">' + UI.escapeHtml(greeting(user)) + "</h2>" +
      '<p class="page-description mb-0">Institution-wide overview of academic operations.</p></div>' +
      '<div class="d-flex flex-wrap gap-2">' +
      '<a class="btn btn-primary btn-sm" href="/pages/enrollments.html?enroll=1">Add student</a>' +
      '<a class="btn btn-outline-primary btn-sm" href="/pages/reports.html">Open reports</a>' +
      '<a class="btn btn-outline-primary btn-sm" href="/pages/announcements.html">Post announcement</a></div></div>' +
      '<div class="row g-3 mb-3">' +
      statCard("Students", data.totalStudents, "Registered learners", "students") +
      statCard("Instructors", data.totalInstructors, "Active faculty", "instructors", "accent-teal") +
      statCard("Enrollments", data.totalEnrollments, "Across all schedules", "enrollments", "accent-amber") +
      statCard("Attendance rate", UI.number(data.attendanceRate, 1) + "%", "All recorded sessions", "attendance", "accent-violet") +
      "</div>" +
      '<div class="row g-3 mb-3">' +
      '<div class="col-lg-4">' + card("Students by program", '<div class="chart-box chart-sm"><canvas id="programChart"></canvas></div>') + "</div>" +
      '<div class="col-lg-4">' + card("Grade distribution", '<div class="chart-box chart-sm"><canvas id="gradeChart"></canvas></div>') + "</div>" +
      '<div class="col-lg-4">' + card("Attendance trend", '<div class="chart-box chart-sm"><canvas id="attendanceTrendChart"></canvas></div>') + "</div>" +
      "</div>" +
      '<div class="row g-3">' +
      '<div class="col-lg-5">' + card("Academic management",
        '<a class="list-row text-decoration-none" href="/pages/students.html"><div class="flex-grow-1 fw-semibold">Student records</div>' + UI.icon("chevron") + "</a>" +
        '<a class="list-row text-decoration-none" href="/pages/subjects.html"><div class="flex-grow-1 fw-semibold">Subjects and curriculum</div>' + UI.icon("chevron") + "</a>" +
        '<a class="list-row text-decoration-none" href="/pages/enrollments.html"><div class="flex-grow-1 fw-semibold">Enrollments</div>' + UI.icon("chevron") + "</a>" +
        '<a class="list-row text-decoration-none" href="/pages/reports.html"><div class="flex-grow-1 fw-semibold">Academic reports</div>' + UI.icon("chevron") + "</a>") + "</div>" +
      '<div class="col-lg-4">' + card("Today's classes", scheduleList(data.todaySchedule, "No classes scheduled today.")) + "</div>" +
      '<div class="col-lg-3">' + card("Announcements", announcementList(data.announcements)) + "</div>" +
      "</div>";

    const programs = data.studentsByProgram || [];
    const grades = data.gradeDistribution || [];
    const trend = data.attendanceTrend || [];

    UI.makeChart(document.getElementById("programChart"),
      doughnutConfig(programs.map(function (p) { return p.label; }), programs.map(function (p) { return p.value; })));
    UI.makeChart(document.getElementById("gradeChart"),
      doughnutConfig(grades.map(function (p) { return p.label; }), grades.map(function (p) { return p.value; })));
    if (trend.length) {
      UI.makeChart(document.getElementById("attendanceTrendChart"), lineChartConfig(
        trend.map(function (p) { return p.label; }), trend.map(function (p) { return p.value; }), "Attendance", "#2563eb"));
    }
  }

  function renderSystem(user, data) {
    const rolePoints = data.usersByRole || [];
    const events = data.recentEvents || [];
    root.innerHTML =
      '<div class="d-flex flex-wrap align-items-end justify-content-between gap-2 mb-3">' +
      '<div><h2 class="page-title mb-1">' + UI.escapeHtml(greeting(user)) + "</h2>" +
      '<p class="page-description mb-0">System health, user accounts and integration events.</p></div>' +
      '<div class="d-flex gap-2"><a class="btn btn-outline-primary btn-sm" href="/pages/users.html">Manage users</a>' +
      '<a class="btn btn-primary btn-sm" href="/pages/integration.html">Integration monitor</a></div></div>' +
      '<div class="row g-3 mb-3">' +
      statCard("Total users", data.totalUsers, data.activeUsers + " active", "users") +
      statCard("Students", data.students, data.instructors + " instructors", "students", "accent-teal") +
      statCard("Events processed", data.consumedEvents, data.publishedEvents + " published", "integration", "accent-amber") +
      statCard("Failed events", data.failedEvents, data.lockedUsers + " locked accounts", "activity", data.failedEvents ? "accent-rose" : "") +
      "</div>" +
      '<div class="row g-3 mb-3">' +
      '<div class="col-lg-4">' + card("Users by role", '<div class="chart-box chart-sm"><canvas id="roleChart"></canvas></div>') + "</div>" +
      '<div class="col-lg-8">' + card("Service health",
        '<div class="row g-2">' +
        '<div class="col-md-4"><div class="integration-status"><span class="status-dot ' + (data.databaseConnected ? "up" : "down") + '"></span>' +
        "<div><div class=\"fw-semibold\">MySQL database</div><div class=\"meta\">" + (data.databaseConnected ? "Connected" : "Unavailable") + "</div></div></div></div>" +
        '<div class="col-md-4"><div class="integration-status"><span class="status-dot ' + (data.rabbitConnected ? "up" : (data.rabbitEnabled ? "down" : "warn")) + '"></span>' +
        "<div><div class=\"fw-semibold\">RabbitMQ</div><div class=\"meta\">" +
        (data.rabbitEnabled ? (data.rabbitConnected ? "Connected" : "Enabled but unreachable") : "Disabled — local fallback") + "</div></div></div></div>" +
        '<div class="col-md-4"><div class="integration-status"><span class="status-dot ' + (data.failedEvents ? "warn" : "up") + '"></span>' +
        "<div><div class=\"fw-semibold\">Event pipeline</div><div class=\"meta\">" + data.failedEvents + " failed · " + data.consumedEvents + " consumed</div></div></div></div>" +
        "</div>" +
        '<div class="mt-3">' + eventTable(events) + "</div>") + "</div>" +
      "</div>" +
      '<div class="row g-3">' +
      '<div class="col-lg-7">' + card("Recent activity", activityList(data.recentActivities)) + "</div>" +
      '<div class="col-lg-5">' + card("Account status",
        '<div class="list-row"><div class="flex-grow-1">Active accounts</div><span class="badge-soft green">' + data.activeUsers + "</span></div>" +
        '<div class="list-row"><div class="flex-grow-1">Locked accounts</div><span class="badge-soft red">' + data.lockedUsers + "</span></div>" +
        '<div class="list-row"><div class="flex-grow-1">Administrators</div><span class="badge-soft violet">' + data.admins + "</span></div>" +
        '<div class="list-row"><div class="flex-grow-1">System administrators</div><span class="badge-soft blue">' + data.systemAdmins + "</span></div>") + "</div>" +
      "</div>";

    UI.makeChart(document.getElementById("roleChart"),
      doughnutConfig(rolePoints.map(function (p) { return p.label; }), rolePoints.map(function (p) { return p.value; })));
  }

  function eventTable(events) {
    if (!events.length) {
      return '<div class="empty-state py-4">' + UI.icon("integration") + "<h4>No events yet</h4><p>Published events will show up here.</p></div>";
    }
    return '<div class="table-responsive"><table class="table table-sm align-middle mb-0">' +
      '<thead><tr><th>Event</th><th>Status</th><th>When</th></tr></thead><tbody>' +
      events.slice(0, 6).map(function (e) {
        return '<tr><td><div class="fw-semibold" style="font-size:.8rem;">' + UI.escapeHtml(e.eventType) + "</div>" +
          '<div class="text-muted-2" style="font-size:.7rem;">' + UI.escapeHtml(e.eventId.slice(0, 8)) + "…</div></td>" +
          "<td>" + UI.badge(e.status) + "</td>" +
          '<td class="text-muted-2" style="font-size:.74rem;">' + UI.relativeTime(e.createdAt) + "</td></tr>";
      }).join("") + "</tbody></table></div>";
  }

  App.initPage(async function (user) {
    const data = await api("/dashboard");
    if (user.role === "STUDENT") renderStudent(user, data);
    else if (user.role === "INSTRUCTOR") renderInstructor(user, data);
    else if (user.role === "ADMIN") renderAdmin(user, data);
    else renderSystem(user, data);
  });
})();
