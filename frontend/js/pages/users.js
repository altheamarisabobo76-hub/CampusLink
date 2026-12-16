/* CampusLink - user accounts */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("usersTableBody");
  const statsEl = document.getElementById("userStats");
  const countEl = document.getElementById("usersCount");
  const form = document.getElementById("userForm");
  const modalEl = document.getElementById("userModal");
  const resetModalEl = document.getElementById("resetPasswordModal");
  const isSystem = Page.isSystem();
  let rows = [];
  let currentId = null;

  function statCard(label, value, hint, iconName, accent) {
    return '<div class="col-6 col-xl-3"><div class="stat-card ' + (accent || "") + '">' +
      '<div class="stat-icon">' + UI.icon(iconName) + "</div>" +
      '<div class="stat-label">' + UI.escapeHtml(label) + "</div>" +
      '<div class="stat-value">' + UI.escapeHtml(value) + "</div>" +
      (hint ? '<div class="stat-hint">' + UI.escapeHtml(hint) + "</div>" : "") + "</div></div>";
  }

  function canManage(row) {
    if (isSystem) return true;
    return row.role !== "ADMIN" && row.role !== "SYSTEM_ADMIN";
  }

  function renderStats() {
    const active = rows.filter(function (r) { return r.status === "ACTIVE"; }).length;
    const locked = rows.filter(function (r) { return r.status === "LOCKED"; }).length;
    const admins = rows.filter(function (r) { return r.role === "ADMIN"; }).length;
    const sysAdmins = rows.filter(function (r) { return r.role === "SYSTEM_ADMIN"; }).length;
    statsEl.innerHTML =
      statCard("Staff accounts", rows.length, "Admins and instructors (students managed separately)", "users") +
      statCard("Active", active, "Can sign in", "check", "accent-teal") +
      statCard("Locked", locked, "Require a reset", "lock", locked ? "accent-rose" : "accent-violet") +
      statCard("Administrators", admins + sysAdmins, "ADMIN + SYSTEM_ADMIN", "settings", "accent-amber");
  }

  function actions(row) {
    if (!canManage(row)) {
      return '<span class="badge-soft gray" title="Only a system administrator can manage administrator accounts">Protected</span>';
    }
    return '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit account">' + UI.icon("edit") + "</button>" +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="reset" data-id="' + row.id + '" title="Reset password">' + UI.icon("lock") + "</button>" +
      '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete account">' + UI.icon("trash") + "</button></div>";
  }

  function render() {
    tbody.innerHTML = rows.length ? rows.map(function (row) {
      return "<tr>" +
        '<td><div class="user-cell"><div class="avatar">' + UI.initials(row.fullName) + "</div>" +
        '<div class="min-w-0"><div class="u-name">' + UI.escapeHtml(row.fullName) + "</div>" +
        '<div class="u-sub">@' + UI.escapeHtml(row.username) + "</div></div></div></td>" +
        "<td>" + UI.badge(row.role) + "</td>" +
        "<td>" + UI.badge(row.status) + "</td>" +
        '<td><div style="font-size:.8rem;">' + UI.escapeHtml(row.email) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.phone || "No phone") + "</div></td>" +
        '<td class="text-muted-2" style="font-size:.76rem;">' + (row.lastLoginAt ? UI.relativeTime(row.lastLoginAt) : "Never") + "</td>" +
        '<td class="text-center"><span class="badge-soft ' + (row.failedLoginAttempts ? "amber" : "gray") + '">' +
        (row.failedLoginAttempts || 0) + "</span></td>" +
        "<td>" + actions(row) + "</td></tr>";
    }).join("") : Page.emptyRow(7, "No users found", "Adjust the filters or add a new account.");
    countEl.textContent = rows.length + (rows.length === 1 ? " account" : " accounts") + " (students hidden)";
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(7);
    try {
      rows = await api("/users" + Page.query({
        q: document.getElementById("userSearch").value.trim(),
        role: document.getElementById("userRoleFilter").value,
        status: document.getElementById("userStatusFilter").value
      }));
      renderStats();
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(7, "Unable to load users", error.message);
      statsEl.innerHTML = "";
      Page.showError(error);
    }
  }

  async function loadRoles() {
    try {
      const roles = await api("/users/roles");
      const allowed = roles.filter(function (r) { return r.name !== "STUDENT"; });
      Page.fillSelect(document.getElementById("userRoleFilter"), allowed, "name", function (r) {
        return UI.prettyEnum(r.name) + " (" + r.userCount + ")";
      }, "All roles");
      Page.fillSelect(document.getElementById("userRole"), allowed, "name", function (r) {
        return UI.prettyEnum(r.name);
      }, "Select role");
    } catch (error) {
      Page.showError(error);
    }
  }

  function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("userFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("userId").value = "";
    document.getElementById("userStatus").value = "ACTIVE";
    const password = document.getElementById("userPassword");
    const hint = document.getElementById("userPasswordHint");
    const help = document.getElementById("userPasswordHelp");

    if (row) {
      currentId = row.id;
      document.getElementById("userModalTitle").textContent = "Edit user";
      document.getElementById("userId").value = row.id;
      document.getElementById("userFullName").value = row.fullName;
      document.getElementById("userUsername").value = row.username;
      document.getElementById("userEmail").value = row.email;
      document.getElementById("userRole").value = row.role;
      document.getElementById("userStatus").value = row.status;
      document.getElementById("userPhone").value = row.phone || "";
      password.required = false;
      hint.textContent = "(leave blank to keep)";
      help.textContent = "Leave blank to keep the current password.";
    } else {
      currentId = null;
      document.getElementById("userModalTitle").textContent = "Add user";
      password.required = true;
      hint.textContent = "*";
      help.textContent = "Required when creating the account (8–72 characters).";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  function openReset(row) {
    document.getElementById("resetPasswordUserId").value = row.id;
    document.getElementById("resetPasswordValue").value = "";
    document.getElementById("resetPasswordAlert").innerHTML = "";
    document.getElementById("resetPasswordTarget").textContent = "Reset the password for " + row.fullName + " (@" + row.username + ").";
    bootstrap.Modal.getOrCreateInstance(resetModalEl).show();
  }

  document.getElementById("addUserBtn").addEventListener("click", function () { openForm(null); });
  document.getElementById("userApplyBtn").addEventListener("click", load);
  document.getElementById("userResetBtn").addEventListener("click", function () {
    document.getElementById("userSearch").value = "";
    document.getElementById("userRoleFilter").value = "";
    document.getElementById("userStatusFilter").value = "";
    load();
  });
  document.getElementById("userSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row || !canManage(row)) return;
    if (action === "edit") return openForm(row);
    if (action === "reset") return openReset(row);
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete user account?",
        message: "Delete the account for " + row.fullName + " (@" + row.username + ")? Linked student or instructor records may block deletion.",
        confirmText: "Delete account"
      });
      if (!ok) return;
      try {
        await api("/users/" + id, { method: "DELETE" });
        Page.success("User account deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("userFormAlert").innerHTML = "";
    if (!form.checkValidity()) { form.classList.add("was-validated"); return; }
    const body = {
      fullName: document.getElementById("userFullName").value.trim(),
      username: document.getElementById("userUsername").value.trim(),
      email: document.getElementById("userEmail").value.trim(),
      role: document.getElementById("userRole").value,
      status: document.getElementById("userStatus").value,
      phone: document.getElementById("userPhone").value.trim()
    };
    const password = document.getElementById("userPassword").value;
    if (password) body.password = password;
    const save = document.getElementById("userSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/users/" + currentId, { method: "PUT", body: body });
        Page.success("User account updated.");
      } else {
        await api("/users", { method: "POST", body: body });
        Page.success("User account created.");
      }
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("userFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  document.getElementById("resetPasswordForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const id = Number(document.getElementById("resetPasswordUserId").value);
    const password = document.getElementById("resetPasswordValue").value;
    const alertEl = document.getElementById("resetPasswordAlert");
    if (password.length < 8) {
      alertEl.innerHTML = '<div class="alert alert-warning py-2" style="font-size:.82rem;">Password must be at least 8 characters.</div>';
      return;
    }
    const save = document.getElementById("resetPasswordBtn");
    UI.setLoading(save, true, "Resetting...");
    try {
      await api("/users/" + id + "/reset-password", { method: "PUT", body: { newPassword: password } });
      Page.success("Password reset.");
      bootstrap.Modal.getOrCreateInstance(resetModalEl).hide();
      load();
    } catch (error) {
      alertEl.innerHTML = '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () {
    loadRoles();
    load();
  });
})();
