/* CampusLink - students management */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("studentsTableBody");
  const countEl = document.getElementById("studentsCount");
  const form = document.getElementById("studentForm");
  const modalEl = document.getElementById("studentModal");
  const viewModalEl = document.getElementById("studentViewModal");
  const canManage = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  let rows = [];
  let currentId = null;

  if (!canManage) {
    const add = document.getElementById("addStudentBtn");
    if (add) add.classList.add("d-none");
  }

  function filters() {
    return {
      q: document.getElementById("studentSearch").value.trim(),
      program: document.getElementById("studentProgramFilter").value,
      yearLevel: document.getElementById("studentYearFilter").value
    };
  }

  function actions(row) {
    let html = '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="view" data-id="' + row.id + '" title="View profile">' + UI.icon("eye") + "</button>";
    if (canManage) {
      html += '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
        '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete">' + UI.icon("trash") + "</button>";
    }
    return html + "</div>";
  }

  function render() {
    if (!rows.length) {
      tbody.innerHTML = Page.emptyRow(7, "No students found", "Adjust the filters or add a new student record.");
    } else {
      tbody.innerHTML = rows.map(function (row) {
        return "<tr>" +
          '<td><div class="user-cell"><div class="avatar">' + UI.initials(row.fullName) + "</div>" +
          '<div class="min-w-0"><div class="u-name text-truncate">' + UI.escapeHtml(row.fullName) + "</div>" +
          '<div class="u-sub">' + UI.escapeHtml(row.studentNumber) + " · @" + UI.escapeHtml(row.username) + "</div></div></div></td>" +
          "<td><div>" + UI.escapeHtml(row.program) + '</div><div class="text-muted-2" style="font-size:.72rem;">Year ' +
          UI.escapeHtml(row.yearLevel) + "</div></td>" +
          "<td>" + UI.escapeHtml(row.section || "—") + "</td>" +
          '<td><div style="font-size:.8rem;">' + UI.escapeHtml(row.email) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.phone || "No phone") + "</div></td>" +
          "<td>" + UI.badge(row.enrollmentStatus) + "</td>" +
          "<td>" + UI.badge(row.accountStatus) + "</td>" +
          "<td>" + actions(row) + "</td></tr>";
      }).join("");
    }
    countEl.textContent = rows.length + (rows.length === 1 ? " student" : " students");
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(7);
    try {
      rows = await api("/students" + Page.query(filters()));
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(7, "Unable to load students", error.message);
      Page.showError(error);
    }
  }

  function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("studentFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("studentId").value = "";
    document.getElementById("studentEnrollmentStatus").value = "ENROLLED";
    document.getElementById("studentAccountStatus").value = "ACTIVE";
    document.getElementById("studentYearLevel").value = "1";
    const password = document.getElementById("studentPassword");
    const hint = document.getElementById("studentPasswordHint");
    const help = document.getElementById("studentPasswordHelp");

    if (row) {
      currentId = row.id;
      document.getElementById("studentModalTitle").textContent = "Edit student";
      document.getElementById("studentId").value = row.id;
      password.required = false;
      hint.textContent = "(leave blank to keep current)";
      help.textContent = "Leave blank to keep the existing password.";
      UI.fillForm(form, Object.assign({}, row, { status: row.accountStatus, dateOfBirth: row.dateOfBirth || "" }));
    } else {
      currentId = null;
      document.getElementById("studentModalTitle").textContent = "Add student";
      password.required = true;
      hint.textContent = "*";
      help.textContent = "Required when creating the account. Minimum 8 characters.";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  async function openView(id) {
    const body = document.getElementById("studentViewBody");
    body.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading profile...</div>';
    bootstrap.Modal.getOrCreateInstance(viewModalEl).show();
    try {
      const s = await api("/students/" + id);
      body.innerHTML =
        '<div class="d-flex align-items-center gap-3 mb-3">' +
        '<div class="avatar avatar-lg">' + UI.initials(s.fullName) + "</div>" +
        '<div><h4 class="mb-1" style="font-size:1.1rem;">' + UI.escapeHtml(s.fullName) + "</h4>" +
        '<div class="text-muted-2" style="font-size:.82rem;">' + UI.escapeHtml(s.studentNumber) + " · " + UI.escapeHtml(s.email) + "</div>" +
        '<div class="mt-1">' + UI.badge(s.enrollmentStatus) + " " + UI.badge(s.accountStatus) + "</div></div></div>" +
        Page.detailGrid([
          Page.detailItem("Program", UI.escapeHtml(s.program)),
          Page.detailItem("Year level", UI.escapeHtml(s.yearLevel)),
          Page.detailItem("Section", UI.escapeHtml(s.section)),
          Page.detailItem("Username", UI.escapeHtml(s.username)),
          Page.detailItem("Phone", UI.escapeHtml(s.phone)),
          Page.detailItem("Date of birth", UI.fmtDate(s.dateOfBirth)),
          Page.detailItem("Gender", UI.escapeHtml(s.gender)),
          Page.detailItem("Guardian", UI.escapeHtml(s.guardianName)),
          Page.detailItem("Guardian phone", UI.escapeHtml(s.guardianPhone)),
          Page.detailItem("Registered", UI.fmtDateTime(s.createdAt)),
          Page.detailItem("Address", UI.escapeHtml(s.address), true)
        ]);
    } catch (error) {
      body.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  document.getElementById("addStudentBtn").addEventListener("click", function () { openForm(null); });

  document.getElementById("studentSearchBtn").addEventListener("click", load);
  document.getElementById("studentResetBtn").addEventListener("click", function () {
    document.getElementById("studentSearch").value = "";
    document.getElementById("studentProgramFilter").value = "";
    document.getElementById("studentYearFilter").value = "";
    load();
  });
  document.getElementById("studentSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (action === "view") return openView(id);
    if (!canManage || !row) return;
    if (action === "edit") {
      try {
        const fresh = await api("/students/" + id);
        openForm(fresh);
      } catch (error) { Page.showError(error); }
    }
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete student?",
        message: "This permanently deletes " + row.fullName + " and all related enrollments, attendance and grades.",
        confirmText: "Delete student"
      });
      if (!ok) return;
      try {
        await api("/students/" + id, { method: "DELETE" });
        Page.success("Student deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("studentFormAlert").innerHTML = "";
    if (!form.checkValidity()) {
      form.classList.add("was-validated");
      return;
    }
    const body = UI.formToObject(form);
    if (body.yearLevel) body.yearLevel = Number(body.yearLevel);
    if (!body.password) delete body.password;
    const save = document.getElementById("studentSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/students/" + currentId, { method: "PUT", body: body });
        Page.success("Student updated.");
      } else {
        await api("/students", { method: "POST", body: body });
        Page.success("Student created.");
      }
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("studentFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () { load(); });
})();
