/* CampusLink - subjects management */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const tbody = document.getElementById("subjectsTableBody");
  const countEl = document.getElementById("subjectsCount");
  const form = document.getElementById("subjectForm");
  const modalEl = document.getElementById("subjectModal");
  const canManage = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  let rows = [];
  let currentId = null;

  if (!canManage) {
    const add = document.getElementById("addSubjectBtn");
    if (add) add.classList.add("d-none");
  }

  function filters() {
    return {
      q: document.getElementById("subjectSearch").value.trim(),
      program: document.getElementById("subjectProgramFilter").value,
      semester: document.getElementById("subjectSemesterFilter").value
    };
  }

  function render() {
    tbody.innerHTML = rows.length ? rows.map(function (row) {
      let actions = '<div class="d-flex justify-content-end gap-1">';
      actions += '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="view" data-id="' + row.id + '" title="View">' + UI.icon("eye") + "</button>";
      if (canManage) {
        actions += '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
          '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete">' + UI.icon("trash") + "</button>";
      }
      actions += "</div>";
      return "<tr>" +
        '<td><span class="badge-soft blue">' + UI.escapeHtml(row.subjectCode) + "</span></td>" +
        '<td><div class="fw-semibold">' + UI.escapeHtml(row.subjectName) + "</div>" +
        '<div class="text-muted-2" style="font-size:.72rem;max-width:360px;" class="text-truncate">' +
        UI.escapeHtml(String(row.description || "").slice(0, 90)) + "</div></td>" +
        "<td>" + UI.escapeHtml(row.units) + "</td>" +
        "<td>" + UI.escapeHtml(row.program || "—") + "</td>" +
        "<td>" + UI.escapeHtml(row.semester || "—") + "</td>" +
        "<td>" + actions + "</td></tr>";
    }).join("") : Page.emptyRow(6, "No subjects found", "Adjust the filters or add a new subject.");
    countEl.textContent = rows.length + (rows.length === 1 ? " subject" : " subjects");
  }

  async function load() {
    tbody.innerHTML = Page.loadingRow(6);
    try {
      rows = await api("/subjects" + Page.query(filters()));
      render();
    } catch (error) {
      tbody.innerHTML = Page.emptyRow(6, "Unable to load subjects", error.message);
      Page.showError(error);
    }
  }

  function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("subjectFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("subjectId").value = "";
    document.getElementById("subjectUnits").value = "3";
    if (row) {
      currentId = row.id;
      document.getElementById("subjectModalTitle").textContent = "Edit subject";
      document.getElementById("subjectId").value = row.id;
      UI.fillForm(form, row);
    } else {
      currentId = null;
      document.getElementById("subjectModalTitle").textContent = "Add subject";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  function openView(row) {
    const detail = Page.detailGrid([
      Page.detailItem("Subject code", '<span class="badge-soft blue">' + UI.escapeHtml(row.subjectCode) + "</span>"),
      Page.detailItem("Units", UI.escapeHtml(row.units)),
      Page.detailItem("Program", UI.escapeHtml(row.program)),
      Page.detailItem("Semester", UI.escapeHtml(row.semester)),
      Page.detailItem("Created", UI.fmtDateTime(row.createdAt)),
      Page.detailItem("Description", UI.escapeHtml(row.description), true)
    ]);
    const modal = document.createElement("div");
    modal.className = "modal fade";
    modal.innerHTML = '<div class="modal-dialog modal-dialog-centered"><div class="modal-content">' +
      '<div class="modal-header"><h5 class="modal-title">' + UI.escapeHtml(row.subjectCode) + " — " + UI.escapeHtml(row.subjectName) + "</h5>" +
      '<button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>' +
      '<div class="modal-body">' + detail + "</div>" +
      '<div class="modal-footer"><button class="btn btn-light border" data-bs-dismiss="modal">Close</button></div></div></div>';
    document.body.appendChild(modal);
    modal.addEventListener("hidden.bs.modal", function () { modal.remove(); });
    bootstrap.Modal.getOrCreateInstance(modal).show();
  }

  document.getElementById("addSubjectBtn").addEventListener("click", function () { openForm(null); });
  document.getElementById("subjectSearchBtn").addEventListener("click", load);
  document.getElementById("subjectResetBtn").addEventListener("click", function () {
    document.getElementById("subjectSearch").value = "";
    document.getElementById("subjectProgramFilter").value = "";
    document.getElementById("subjectSemesterFilter").value = "";
    load();
  });
  document.getElementById("subjectSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  tbody.addEventListener("click", async function (event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = Number(button.getAttribute("data-id"));
    const action = button.getAttribute("data-action");
    const row = rows.find(function (r) { return r.id === id; });
    if (!row) return;
    if (action === "view") return openView(row);
    if (!canManage) return;
    if (action === "edit") return openForm(row);
    if (action === "delete") {
      const ok = await UI.confirm({
        title: "Delete subject?",
        message: "Deleting " + row.subjectCode + " is only possible when no schedules reference it.",
        confirmText: "Delete subject"
      });
      if (!ok) return;
      try {
        await api("/subjects/" + id, { method: "DELETE" });
        Page.success("Subject deleted.");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("subjectFormAlert").innerHTML = "";
    if (!form.checkValidity()) { form.classList.add("was-validated"); return; }
    const body = UI.formToObject(form);
    if (body.units) body.units = Number(body.units);
    const save = document.getElementById("subjectSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/subjects/" + currentId, { method: "PUT", body: body });
        Page.success("Subject updated.");
      } else {
        await api("/subjects", { method: "POST", body: body });
        Page.success("Subject created.");
      }
      Page.clearCache("subjects");
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("subjectFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () { load(); });
})();
