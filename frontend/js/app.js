/* CampusLink - authenticated application shell, navigation and session guard */
(function () {
  "use strict";

  const S = window.CampusLink.Session;
  const api = window.CampusLink.api;

  const PAGE_META = {
    dashboard: { title: "Dashboard", subtitle: "Your campus at a glance", section: "Overview" },
    students: { title: "Students", subtitle: "Student records and enrollment profiles", section: "Academic" },
    instructors: { title: "Instructors", subtitle: "Faculty records and departments", section: "Academic" },
    subjects: { title: "Subjects", subtitle: "Curriculum subjects and units", section: "Academic" },
    classrooms: { title: "Classrooms", subtitle: "Rooms, buildings and capacity", section: "Academic" },
    schedules: { title: "Schedules", subtitle: "Class timetables and room assignments", section: "Academic" },
    enrollments: { title: "Enrollments", subtitle: "Students enrolled in class sections", section: "Academic" },
    attendance: { title: "Attendance", subtitle: "Daily attendance records and summaries", section: "Records" },
    grades: { title: "Grades", subtitle: "Final ratings, remarks and grade summaries", section: "Records" },
    announcements: { title: "Announcements", subtitle: "Campus bulletins and updates", section: "Communication" },
    notifications: { title: "Notifications", subtitle: "Your personal alerts", section: "Communication" },
    reports: { title: "Reports", subtitle: "Live data, charts and exports", section: "Insights" },
    "activity-logs": { title: "Activity Logs", subtitle: "Audit trail of system activity", section: "Insights" },
    users: { title: "User Accounts", subtitle: "Accounts, roles and access status", section: "Administration" },
    settings: { title: "System Settings", subtitle: "Institution and policy configuration", section: "Administration" },
    integration: { title: "Integration Monitor", subtitle: "RabbitMQ events, queue and service health", section: "Administration" },
    profile: { title: "My Profile", subtitle: "Personal details and password", section: "Account" }
  };

  const NAV = [
    { section: "Overview", items: [
      { page: "dashboard", href: "/pages/dashboard.html", label: "Dashboard", icon: "dashboard", roles: ["STUDENT", "INSTRUCTOR", "ADMIN", "SYSTEM_ADMIN"] }
    ]},
    { section: "Academic", items: [
      // Admin-only academic management pages. Instructors access student lists via schedules/attendance contexts.
      { page: "students", href: "/pages/students.html", label: "Students", icon: "students", roles: ["ADMIN"] },
      { page: "instructors", href: "/pages/instructors.html", label: "Instructors", icon: "instructors", roles: ["ADMIN"] },
      { page: "subjects", href: "/pages/subjects.html", label: "Subjects", icon: "subjects", roles: ["ADMIN"] },
      { page: "classrooms", href: "/pages/classrooms.html", label: "Classrooms", icon: "classrooms", roles: ["ADMIN"] },
      { page: "schedules", href: "/pages/schedules.html", label: "Schedules", icon: "schedules", roles: ["STUDENT", "INSTRUCTOR", "ADMIN"], labels: { STUDENT: "My Schedule", INSTRUCTOR: "My Schedule" } },
      { page: "enrollments", href: "/pages/enrollments.html", label: "Enrollments", icon: "enrollments", roles: ["ADMIN"] }
    ]},
    { section: "Records", items: [
      { page: "attendance", href: "/pages/attendance.html", label: "Attendance", icon: "attendance", roles: ["STUDENT", "INSTRUCTOR", "ADMIN"], labels: { STUDENT: "My Attendance" } },
      { page: "grades", href: "/pages/grades.html", label: "Grades", icon: "grades", roles: ["STUDENT", "INSTRUCTOR", "ADMIN"], labels: { STUDENT: "My Grades" } }
    ]},
    { section: "Communication", items: [
      { page: "announcements", href: "/pages/announcements.html", label: "Announcements", icon: "announcements", roles: ["STUDENT", "INSTRUCTOR", "ADMIN"] },
      { page: "notifications", href: "/pages/notifications.html", label: "Notifications", icon: "notifications", roles: ["STUDENT", "INSTRUCTOR", "ADMIN"], badge: true }
    ]},
    { section: "Insights", items: [
      { page: "reports", href: "/pages/reports.html", label: "Reports", icon: "reports", roles: ["ADMIN"] },
      { page: "activity-logs", href: "/pages/activity-logs.html", label: "Activity Logs", icon: "activity", roles: ["SYSTEM_ADMIN"] }
    ]},
    { section: "Administration", items: [
      { page: "users", href: "/pages/users.html", label: "User Accounts", icon: "users", roles: ["SYSTEM_ADMIN"] },
      { page: "settings", href: "/pages/settings.html", label: "Settings", icon: "settings", roles: ["SYSTEM_ADMIN"] },
      { page: "integration", href: "/pages/integration.html", label: "Integration", icon: "integration", roles: ["SYSTEM_ADMIN"] }
    ]},
    { section: "Account", items: [
      { page: "profile", href: "/pages/profile.html", label: "My Profile", icon: "profile", roles: ["STUDENT", "INSTRUCTOR", "ADMIN", "SYSTEM_ADMIN"] }
    ]}
  ];

  let currentUser = null;
  let unreadCount = 0;

  function renderSidebar(page) {
    const aside = document.getElementById("sidebar");
    if (!aside) return;
    const role = currentUser.role;
    let html = '<div class="sidebar-brand">' +
      '<div class="brand-mark">CL</div>' +
      '<div><div class="brand-name">CampusLink</div><div class="brand-sub">Campus Management</div></div>' +
      '</div><div class="sidebar-scroll">';

    NAV.forEach(function (group) {
      const items = group.items.filter(function (item) { return item.roles.indexOf(role) >= 0; });
      if (!items.length) return;
      html += '<div class="nav-section">' + UI.escapeHtml(group.section) + '</div>';
      items.forEach(function (item) {
        const label = (item.labels && item.labels[role]) || item.label;
        const active = item.page === page ? " active" : "";
        html += '<a class="nav-link' + active + '" href="' + item.href + '">' +
          UI.icon(item.icon) + '<span>' + UI.escapeHtml(label) + '</span>' +
          (item.badge ? '<span class="badge rounded-pill bg-danger" id="navUnreadBadge" style="display:none">0</span>' : '') +
          '</a>';
      });
    });

    html += '</div><div class="sidebar-user">' +
      UI.avatar(currentUser) +
      '<div class="flex-grow-1 min-w-0"><div class="u-name text-truncate">' + UI.escapeHtml(currentUser.fullName) + '</div>' +
      '<div class="u-role">' + UI.escapeHtml(UI.prettyEnum(role)) + '</div></div>' +
      '<button class="btn btn-sm text-light p-1" id="sidebarLogout" title="Sign out" aria-label="Sign out">' + UI.icon("logout") + '</button>' +
      '</div>';
    aside.innerHTML = html;
    const logoutBtn = document.getElementById("sidebarLogout");
    if (logoutBtn) logoutBtn.addEventListener("click", logout);
  }

  function renderTopbar(page) {
    const header = document.getElementById("topbar");
    if (!header) return;
    const meta = PAGE_META[page] || { title: "CampusLink", subtitle: "", section: "" };
    header.innerHTML =
      '<button class="btn icon-btn d-lg-none" id="sidebarToggle" aria-label="Open navigation">' + UI.icon("menu") + '</button>' +
      '<div class="flex-grow-1 min-w-0">' +
      (meta.section ? '<div class="page-sub">' + UI.escapeHtml(meta.section) + '</div>' : '') +
      '<h1 class="page-heading text-truncate">' + UI.escapeHtml(meta.title) + '</h1></div>' +
      (currentUser.role === "SYSTEM_ADMIN" ? "" :
        '<a class="btn icon-btn" href="/pages/notifications.html" title="Notifications" aria-label="Notifications">' +
        UI.icon("notifications") + '<span class="dot" id="topbarDot" style="display:none"></span></a>') +
      '<div class="dropdown">' +
      '<button class="btn p-0 border-0 bg-transparent d-flex align-items-center gap-2" data-bs-toggle="dropdown" aria-expanded="false">' +
      UI.avatar(currentUser) +
      '<span class="d-none d-md-block text-start"><span class="d-block" style="font-size:.8rem;font-weight:700;line-height:1.1">' + UI.escapeHtml(currentUser.fullName) + '</span>' +
      '<span class="d-block text-muted-2" style="font-size:.68rem">' + UI.escapeHtml(UI.prettyEnum(currentUser.role)) + '</span></span>' +
      '</button>' +
      '<ul class="dropdown-menu dropdown-menu-end shadow-sm">' +
      '<li><a class="dropdown-item" href="/pages/profile.html">' + UI.icon("profile") + ' My profile</a></li>' +
      '<li><hr class="dropdown-divider"></li>' +
      '<li><button class="dropdown-item text-danger" id="topbarLogout">' + UI.icon("logout") + ' Sign out</button></li>' +
      '</ul></div>';

    const toggle = document.getElementById("sidebarToggle");
    if (toggle) toggle.addEventListener("click", function () { document.body.classList.toggle("sidebar-open"); });
    const topLogout = document.getElementById("topbarLogout");
    if (topLogout) topLogout.addEventListener("click", logout);
  }

  async function refreshUnread() {
    if (!S.isAuthenticated()) return;
    try {
      const result = await api("/notifications/unread-count");
      unreadCount = result && typeof result.unread === "number" ? result.unread : 0;
      const badge = document.getElementById("navUnreadBadge");
      const dot = document.getElementById("topbarDot");
      if (badge) {
        badge.textContent = unreadCount > 99 ? "99+" : String(unreadCount);
        badge.style.display = unreadCount > 0 ? "" : "none";
      }
      if (dot) dot.style.display = unreadCount > 0 ? "" : "none";
    } catch (e) { /* silent */ }
  }

  async function logout() {
    try { await api("/auth/logout", { method: "POST", allowUnauthorized: true }); } catch (e) { /* ignore */ }
    S.clear();
    location.replace("/index.html");
  }

  const ready = (async function bootstrap() {
    const page = document.body.getAttribute("data-page") || "";
    if (!page) return null;
    if (!S.isAuthenticated()) {
      location.replace("/index.html?next=" + encodeURIComponent(location.pathname + location.search));
      return null;
    }
    try {
      currentUser = await api("/auth/me");
      S.setUser(currentUser);
    } catch (e) {
      S.clear();
      location.replace("/index.html");
      return null;
    }
    if (!isPageAllowedForRole(page, currentUser.role)) {
      location.replace("/pages/dashboard.html");
      return null;
    }
    document.title = ((PAGE_META[page] && PAGE_META[page].title) || "CampusLink") + " · CampusLink";
    renderSidebar(page);
    renderTopbar(page);
    refreshUnread();
    setInterval(refreshUnread, 60000);
    const backdrop = document.getElementById("sidebarBackdrop");
    if (backdrop) backdrop.addEventListener("click", function () { document.body.classList.remove("sidebar-open"); });
    return currentUser;
  })();

  function isPageAllowedForRole(page, role) {
    for (var g = 0; g < NAV.length; g++) {
      var items = NAV[g].items;
      for (var i = 0; i < items.length; i++) {
        if (items[i].page === page) {
          return items[i].roles.indexOf(role) >= 0;
        }
      }
    }
    // Unknown page: allow if authenticated (e.g., profile already handled)
    return true;
  }

  function initPage(fn) {
    ready.then(function (me) {
      if (!me) return;
      var page = document.body.getAttribute("data-page") || "";
      if (!isPageAllowedForRole(page, me.role)) {
        UI.toast("You do not have access to that page.", "danger", 4000);
        location.replace("/pages/dashboard.html");
        return;
      }
      Promise.resolve(fn(me)).catch(function (error) {
        console.error(error);
        UI.toast(error && error.message ? error.message : "Something went wrong while loading this page.", "danger", 6000);
      });
    }).catch(function (error) {
      console.error(error);
      UI.toast(error && error.message ? error.message : "Unable to start the application.", "danger", 6000);
    });
  }

  window.App = {
    ready: ready,
    initPage: initPage,
    user: function () { return currentUser; },
    refreshUnread: refreshUnread,
    logout: logout,
    pageMeta: PAGE_META
  };
})();
