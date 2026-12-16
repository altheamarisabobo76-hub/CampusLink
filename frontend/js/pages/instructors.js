/* CampusLink - instructors management */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("instructorsTableBody");
  const countEl = document.getElementById("instructorsCount");
  const form = document.getElementById("instructorForm");
  const modalEl = document.getElementById("instructorModal");
  const viewModalEl = document.getElementById("instructorViewModal");
  const canManage = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  let rows = [];
  let currentId = null;

  if (!canManage) {
    const add = document.getElementById("addInstructorBtn");
    if (add) add.classList.add("d-none");
  }

  function filters() {
    return {
      q: document.getElementById("instructorSearch").value.trim(),
      department: document.getElementById("instructorDeptFilter").value
    };
  }

  function actions(row) {
    let html = '<div class="d-flex justify-content-end gap-1">' +
      '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="view" data-id="' + row.id + '" title="View">' + UI.icon("eye") + "</button>";
    if (canManage) {
      html += '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
        '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete">' + UI.icon("trash") + "</button>";
    }
    return html + "</div>";
  }

  function render() {
    if (!rows.length) {
      tbody.innerHTML = Page.emptyRow(6, "No instructors found", "Adjust the filters or add a new instructor.");
    } else {
      tbody.innerHTML = rows.map(function (row) {
        return "<tr>" +
          '<td><div class="user-cell"><div class="avatar">' + UI.initials(row.fullName) + "</div>" +
          '<div class="min-w-0"><div class="u-name">' + UI.escapeHtml(row.fullName) + "</div>" +
          '<div class="u-sub">' + UI.escapeHtml(row.employeeNumber) + " · @" + UI.escapeHtml(row.username) + "</div></div></div></td>" +
          "<td>" + UI.escapeHtml(row.department) + "</td>" +
          "<td>" + UI.escapeHtml(row.position || "—") + "</td>" +
          '<td><div style="font-size:.8rem;">' + UI.escapeHtml(row.email) + "</div>" +
          '<div class="text-muted-2" style="font-size:.72rem;">' + UI.escapeHtml(row.phone || "No phone") + "</div></td>" +
          "<td>" + UI.badge(row.accountStatus) + "</td>" +
          "<td>" + actions(row) + "</td></tr>";
      }).join("");
    }
    countEl.textContent = rows.length + (rows.length === 1 ? " instructor" : " instructors");
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(6);
    try {
      rows = await api("/instructors" + Page.query(filters()));
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(6, "Unable to load instructors", error.message);
      Page.showError(error);
    }
  }

  function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("instructorFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("instructorId").value = "";
    document.getElementById("instructorStatus").value = "ACTIVE";
    const password = document.getElementById("instructorPassword");
    const hint = document.getElementById("instructorPasswordHint");
    const help = document.getElementById("instructorPasswordHelp");

    if (row) {
      currentId = row.id;
      document.getElementById("instructorModalTitle").textContent = "Edit instructor";
      document.getElementById("instructorId").value = row.id;
      password.required = false;
      hint.textContent = "(leave blank to keep current)";
      help.textContent = "Leave blank to keep the existing password.";
      UI.fillForm(form, Object.assign({}, row, { status: row.accountStatus, hireDate: row.hireDate || "" }));
    } else {
      currentId = null;
      document.getElementById("instructorModalTitle").textContent = "Add instructor";
      password.required = true;
      hint.textContent = "*";
      help.textContent = "Required when creating the account. Minimum 8 characters.";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  async function openView(id) {
    const body = document.getElementById("instructorViewBody");
    body.innerHTML = '<div class="text-center py-4"><span class="spinner-border spinner-border-sm me-2"></span>Loading profile...</div>';
    bootstrap.Modal.getOrCreateInstance(viewModalEl).show();
    try {
      const i = await api("/instructors/" + id);
      body.innerHTML =
        '<div class="d-flex align-items-center gap-3 mb-3">' +
        '<div class="avatar avatar-lg">' + UI.initials(i.fullName) + "</div>" +
        '<div><h4 class="mb-1" style="font-size:1.1rem;">' + UI.escapeHtml(i.fullName) + "</h4>" +
        '<div class="text-muted-2" style="font-size:.82rem;">' + UI.escapeHtml(i.employeeNumber) + " · " + UI.escapeHtml(i.email) + "</div>" +
        '<div class="mt-1">' + UI.badge(i.accountStatus) + "</div></div></div>" +
        Page.detailGrid([
          Page.detailItem("Department", UI.escapeHtml(i.department)),
          Page.detailItem("Position", UI.escapeHtml(i.position)),
          Page.detailItem("Specialization", UI.escapeHtml(i.specialization)),
          Page.detailItem("Office", UI.escapeHtml(i.office)),
          Page.detailItem("Phone", UI.escapeHtml(i.phone)),
          Page.detailItem("Hire date", UI.fmtDate(i.hireDate)),
          Page.detailItem("Username", UI.escapeHtml(i.username)),
          Page.detailItem("Created", UI.fmtDateTime(i.createdAt))
        ]);
    } catch (error) {
      body.innerHTML = '<div class="alert alert-danger mb-0">' + UI.escapeHtml(error.message) + "</div>";
    }
  }

  document.getElementById("addInstructorBtn").addEventListener("click", function () { openForm(null); });
  document.getElementById("instructorSearchBtn").addEventListener("click", load);
  document.getElementById("instructorResetBtn").addEventListener("click", function () {
    document.getElementById("instructorSearch").value = "";
    document.getElementById("instructorDeptFilter").value = "";
    load();
  });
  document.getElementById("instructorSearch").addEventListener("keydown", function (event) {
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
      try { openForm(await api("/instructors/" + id)); } catch (error) { Page.showError(error); }
    }
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete instructor?",
        message: "The account for " + row.fullName + " will be deleted. Instructors with existing schedules or announcements cannot be removed.",
        confirmText: "Delete instructor"
      });
      if (!ok) return;
      try {
        await api("/instructors/" + id, { method: "DELETE" });
        Page.success("Instructor deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("instructorFormAlert").innerHTML = "";
    if (!form.checkValidity()) { form.classList.add("was-validated"); return; }
    const body = UI.formToObject(form);
    if (!body.password) delete body.password;
    const save = document.getElementById("instructorSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/instructors/" + currentId, { method: "PUT", body: body });
        Page.success("Instructor updated.");
      } else {
        await api("/instructors", { method: "POST", body: body });
        Page.success("Instructor created.");
      }
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("instructorFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () { load(); });
})();
