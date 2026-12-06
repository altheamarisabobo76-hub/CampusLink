/* CampusLink - system settings */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const CL = window.CampusLink;
  const groupsEl = document.getElementById("settingsGroups");
  const noticeEl = document.getElementById("settingsReadOnlyNotice");
  const saveBtn = document.getElementById("settingsSaveBtn");
  const canEdit = Page.isSystem();
  let settings = [];

  const LABELS = {
    "institution.name": "Institution name",
    "institution.address": "Mailing address",
    "institution.email": "Registrar email",
    "academic.current_year": "Current academic year",
    "academic.current_semester": "Current semester",
    "registration.enabled": "Student self-registration",
    "security.max_login_attempts": "Max failed login attempts",
    "security.lockout_minutes": "Lockout duration (minutes)",
    "attendance.late_threshold_minutes": "Late threshold (minutes)",
    "grading.passing_grade": "Passing grade ceiling",
    "system.maintenance_mode": "Maintenance mode",
    "report.default_semester": "Default report semester"
  };

  function labelFor(setting) {
    return LABELS[setting.settingKey] || UI.prettyEnum(setting.settingKey.split(".").pop());
  }

  function control(setting) {
    const key = setting.settingKey;
    const value = setting.settingValue == null ? "" : setting.settingValue;
    const disabled = canEdit ? "" : " disabled";
    if (key === "registration.enabled" || key === "system.maintenance_mode") {
      return '<select class="form-select" data-setting-key="' + UI.escapeHtml(key) + '"' + disabled + ">" +
        '<option value="true"' + (String(value) === "true" ? " selected" : "") + ">Enabled</option>" +
        '<option value="false"' + (String(value) !== "true" ? " selected" : "") + ">Disabled</option></select>";
    }
    if (key === "academic.current_semester" || key === "report.default_semester") {
      return '<select class="form-select" data-setting-key="' + UI.escapeHtml(key) + '"' + disabled + ">" +
        ["First Semester", "Second Semester", "Summer"].map(function (term) {
          return '<option' + (value === term ? " selected" : "") + ">" + term + "</option>";
        }).join("") + "</select>";
    }
    const type = (key.indexOf("security.") === 0 || key.indexOf("attendance.") === 0 || key === "grading.passing_grade") ? "number" : "text";
    const step = key === "grading.passing_grade" ? ' step="0.01" min="1" max="5"' : (type === "number" ? ' step="1" min="0"' : "");
    return '<input class="form-control" type="' + type + '" data-setting-key="' + UI.escapeHtml(key) + '" value="' +
      UI.escapeHtml(value) + '"' + step + disabled + ">";
  }

  function render() {
    if (!canEdit) {
      noticeEl.innerHTML = '<div class="alert alert-info py-2 mb-3" style="font-size:.84rem;">' +
        "You can review the configuration, but only a system administrator can change settings.</div>";
    } else {
      noticeEl.innerHTML = "";
    }
    saveBtn.classList.toggle("d-none", !canEdit);

    const categories = [];
    settings.forEach(function (setting) {
      if (categories.indexOf(setting.category) < 0) categories.push(setting.category);
    });
    groupsEl.innerHTML = categories.map(function (category) {
      const items = settings.filter(function (s) { return s.category === category; });
      return '<div class="col-lg-6"><div class="card-surface h-100">' +
        '<div class="card-header-flex"><h2>' + UI.escapeHtml(category || "General") + "</h2>" +
        '<span class="text-muted-2" style="font-size:.72rem;">' + items.length + " settings</span></div>" +
        '<div class="card-body-pad">' + items.map(function (setting) {
          return '<div class="setting-row mb-3">' +
            '<label class="form-label mb-1">' + UI.escapeHtml(labelFor(setting)) + "</label>" +
            control(setting) +
            '<div class="form-text">' + UI.escapeHtml(setting.description || setting.settingKey) +
            ' · <code style="font-size:.68rem;">' + UI.escapeHtml(setting.settingKey) + "</code></div></div>";
        }).join("") + "</div></div></div>";
    }).join("");
  }

  async function load() {
    groupsEl.innerHTML = '<div class="col-12 text-center py-5 text-muted-2"><span class="spinner-border spinner-border-sm me-2"></span>Loading settings...</div>';
    try {
      settings = await api("/settings");
      settings.sort(function (a, b) {
        return String(a.category).localeCompare(String(b.category)) ||
          String(a.settingKey).localeCompare(String(b.settingKey));
      });
      render();
    } catch (error) {
      groupsEl.innerHTML = '<div class="col-12"><div class="card-surface p-4 text-center text-muted-2">' +
        UI.escapeHtml(error.message) + "</div></div>";
      Page.showError(error);
    }
  }

  document.getElementById("settingsReloadBtn").addEventListener("click", load);

  saveBtn.addEventListener("click", async function () {
    if (!canEdit) return;
    const changed = [];
    UI.qsa("[data-setting-key]").forEach(function (input) {
      const key = input.getAttribute("data-setting-key");
      const original = settings.find(function (s) { return s.settingKey === key; });
      const value = input.value;
      if (!original || String(original.settingValue) !== String(value)) {
        changed.push({ settingKey: key, settingValue: value });
      }
    });
    if (!changed.length) {
      UI.toast("There are no changes to save.", "info");
      return;
    }
    UI.setLoading(saveBtn, true, "Saving...");
    try {
      settings = await api("/settings/bulk", { method: "PUT", body: { settings: changed } });
      try { localStorage.removeItem("campuslink.publicSettings"); } catch (e) { /* ignore */ }
      await CL.loadPublicSettings(true);
      Page.success(changed.length + " setting(s) saved.");
      load();
    } catch (error) {
      Page.showError(error);
    } finally {
      UI.setLoading(saveBtn, false);
    }
  });

  App.initPage(load);
})();
