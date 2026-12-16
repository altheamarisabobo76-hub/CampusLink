/* CampusLink - classrooms management */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const cards = document.getElementById("classroomCards");
  const form = document.getElementById("classroomForm");
  const modalEl = document.getElementById("classroomModal");
  const canManage = Page.can(["ADMIN", "SYSTEM_ADMIN"]);
  let rows = [];
  let currentId = null;

  if (!canManage) {
    const add = document.getElementById("addClassroomBtn");
    if (add) add.classList.add("d-none");
  }

  function filters() {
    return {
      q: document.getElementById("classroomSearch").value.trim(),
      roomType: document.getElementById("classroomTypeFilter").value
    };
  }

  function render() {
    if (!rows.length) {
      cards.innerHTML = '<div class="col-12"><div class="card-surface">' +
        UI.emptyState("No classrooms found", "Adjust the filters or add a new classroom.") + "</div></div>";
      return;
    }
    cards.innerHTML = rows.map(function (row) {
      const typeClass = row.roomType === "Laboratory" ? "accent-teal" : row.roomType === "Multipurpose" ? "accent-amber" : "";
      let actions = '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="view" data-id="' + row.id + '" title="View">' + UI.icon("eye") + "</button>";
      if (canManage) {
        actions += '<button class="btn btn-sm btn-outline-primary btn-icon" data-action="edit" data-id="' + row.id + '" title="Edit">' + UI.icon("edit") + "</button>" +
          '<button class="btn btn-sm btn-outline-danger btn-icon" data-action="delete" data-id="' + row.id + '" title="Delete">' + UI.icon("trash") + "</button>";
      }
      return '<div class="col-md-6 col-xl-4"><div class="stat-card ' + typeClass + ' h-100">' +
        '<div class="d-flex justify-content-between align-items-start">' +
        '<div class="stat-icon">' + UI.icon("classrooms") + "</div><div class=\"d-flex gap-1\">" + actions + "</div></div>" +
        '<div class="d-flex align-items-baseline gap-2"><span class="stat-value" style="font-size:1.2rem;">' + UI.escapeHtml(row.roomCode) + "</span>" +
        '<span class="badge-soft blue">' + UI.escapeHtml(row.roomType || "Room") + "</span></div>" +
        '<div class="fw-semibold mt-1">' + UI.escapeHtml(row.roomName) + "</div>" +
        '<div class="stat-hint">' + UI.escapeHtml(row.building || "No building") + "</div>" +
        '<div class="d-flex justify-content-between mt-3 pt-2 border-top" style="font-size:.78rem;">' +
        "<span class=\"text-muted-2\">Capacity</span><strong>" + UI.escapeHtml(row.capacity) + " seats</strong></div>" +
        "</div></div>";
    }).join("");
  }

  async function load() {
    cards.innerHTML = '<div class="col-12 text-center py-5 text-muted-2"><span class="spinner-border spinner-border-sm me-2"></span>Loading classrooms...</div>';
    try {
      rows = await api("/classrooms" + Page.query(filters()));
      render();
    } catch (error) {
      cards.innerHTML = '<div class="col-12"><div class="card-surface p-4 text-center text-muted-2">' +
        UI.escapeHtml(error.message) + "</div></div>";
      Page.showError(error);
    }
  }

  function openForm(row) {
    Page.clearInvalid(form);
    document.getElementById("classroomFormAlert").innerHTML = "";
    form.reset();
    document.getElementById("classroomId").value = "";
    document.getElementById("roomCapacity").value = "40";
    if (row) {
      currentId = row.id;
      document.getElementById("classroomModalTitle").textContent = "Edit classroom";
      document.getElementById("classroomId").value = row.id;
      UI.fillForm(form, row);
    } else {
      currentId = null;
      document.getElementById("classroomModalTitle").textContent = "Add classroom";
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  function openView(row) {
    const modal = document.createElement("div");
    modal.className = "modal fade";
    modal.innerHTML = '<div class="modal-dialog modal-dialog-centered"><div class="modal-content">' +
      '<div class="modal-header"><h5 class="modal-title">' + UI.escapeHtml(row.roomCode) + " — " + UI.escapeHtml(row.roomName) + "</h5>" +
      '<button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>' +
      '<div class="modal-body">' + Page.detailGrid([
        Page.detailItem("Room code", UI.escapeHtml(row.roomCode)),
        Page.detailItem("Room type", UI.escapeHtml(row.roomType)),
        Page.detailItem("Building", UI.escapeHtml(row.building)),
        Page.detailItem("Capacity", UI.escapeHtml(row.capacity) + " seats"),
        Page.detailItem("Created", UI.fmtDateTime(row.createdAt))
      ]) + "</div>" +
      '<div class="modal-footer"><button class="btn btn-light border" data-bs-dismiss="modal">Close</button></div></div></div>';
    document.body.appendChild(modal);
    modal.addEventListener("hidden.bs.modal", function () { modal.remove(); });
    bootstrap.Modal.getOrCreateInstance(modal).show();
  }

  document.getElementById("addClassroomBtn").addEventListener("click", function () { openForm(null); });
  document.getElementById("classroomSearchBtn").addEventListener("click", load);
  document.getElementById("classroomResetBtn").addEventListener("click", function () {
    document.getElementById("classroomSearch").value = "";
    document.getElementById("classroomTypeFilter").value = "";
    load();
  });
  document.getElementById("classroomSearch").addEventListener("keydown", function (event) {
    if (event.key === "Enter") { event.preventDefault(); load(); }
  });

  cards.addEventListener("click", async function (event) {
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
        title: "Delete classroom?",
        message: "Deleting " + row.roomCode + " is only possible when no schedules reference it.",
        confirmText: "Delete classroom"
      });
      if (!ok) return;
      try {
        await api("/classrooms/" + id, { method: "DELETE" });
        Page.success("Classroom deleted.");
        Page.clearCache("classrooms");
        load();
      } catch (error) { Page.showError(error); }
    }
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("classroomFormAlert").innerHTML = "";
    if (!form.checkValidity()) { form.classList.add("was-validated"); return; }
    const body = UI.formToObject(form);
    if (body.capacity) body.capacity = Number(body.capacity);
    const save = document.getElementById("classroomSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      if (currentId) {
        await api("/classrooms/" + currentId, { method: "PUT", body: body });
        Page.success("Classroom updated.");
      } else {
        await api("/classrooms", { method: "POST", body: body });
        Page.success("Classroom created.");
      }
      Page.clearCache("classrooms");
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      load();
    } catch (error) {
      document.getElementById("classroomFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(function () { load(); });
})();
