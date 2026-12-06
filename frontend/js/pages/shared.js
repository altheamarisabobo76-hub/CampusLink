/* CampusLink - shared page helpers */
(function () {
  "use strict";

  const CL = window.CampusLink;
  const api = CL.api;
  const Session = CL.Session;
  const cache = {};

  function role() { return Session.role(); }
  function isStudent() { return role() === "STUDENT"; }
  function isInstructor() { return role() === "INSTRUCTOR"; }
  function isAdmin() { return role() === "ADMIN" || role() === "SYSTEM_ADMIN"; }
  function isSystem() { return role() === "SYSTEM_ADMIN"; }
  function can(roles) { return roles.indexOf(role()) >= 0; }

  function query(params) {
    const search = new URLSearchParams();
    Object.keys(params || {}).forEach(function (key) {
      const value = params[key];
      if (value === null || value === undefined || value === "") return;
      search.set(key, value);
    });
    const text = search.toString();
    return text ? "?" + text : "";
  }

  function options(items, valueKey, labelKey, placeholder, selected) {
    let html = '<option value="">' + UI.escapeHtml(placeholder || "Select an option") + "</option>";
    (items || []).forEach(function (item) {
      const value = typeof valueKey === "function" ? valueKey(item) : item[valueKey];
      const label = typeof labelKey === "function" ? labelKey(item) : item[labelKey];
      html += '<option value="' + UI.escapeHtml(value) + '"' +
        (String(value) === String(selected) ? " selected" : "") + ">" +
        UI.escapeHtml(label) + "</option>";
    });
    return html;
  }

  function fillSelect(select, items, valueKey, labelKey, placeholder, selected) {
    if (!select) return;
    select.innerHTML = options(items, valueKey, labelKey, placeholder, selected);
  }

  async function subjects(force) {
    if (!cache.subjects || force) cache.subjects = await api("/subjects/options");
    return cache.subjects;
  }

  async function instructors(force) {
    if (!cache.instructors || force) cache.instructors = await api("/instructors/options");
    return cache.instructors;
  }

  async function classrooms(force) {
    if (!cache.classrooms || force) cache.classrooms = await api("/classrooms/all");
    return cache.classrooms;
  }

  async function students(force) {
    if (!cache.students || force) cache.students = await api("/students/options");
    return cache.students;
  }

  async function schedules(params, force) {
    const key = "schedules:" + JSON.stringify(params || {});
    if (!cache[key] || force) cache[key] = await api("/schedules" + query(params || {}));
    return cache[key];
  }

  function clearCache(prefix) {
    Object.keys(cache).forEach(function (key) {
      if (!prefix || key.indexOf(prefix) === 0) delete cache[key];
    });
  }

  function scheduleLabel(schedule) {
    return schedule.subjectCode + " — " + schedule.subjectName + " (" + schedule.section + ", " +
      UI.prettyEnum(schedule.dayOfWeek) + " " + schedule.startTime + "-" + schedule.endTime + ")";
  }

  function detailItem(label, value, full) {
    return '<div class="' + (full ? "full" : "") + '"><div class="detail-label">' + UI.escapeHtml(label) +
      '</div><div class="detail-value">' + (value === null || value === undefined || value === "" ? "—" : value) + "</div></div>";
  }

  function detailGrid(items) {
    return '<div class="detail-grid">' + items.join("") + "</div>";
  }

  function showError(error) {
    console.error(error);
    UI.toast((error && error.message) || "Something went wrong. Please try again.", "danger", 6000);
  }

  function success(message) { UI.toast(message, "success", 3200); }

  function loadingRow(colspan) {
    return '<tr><td colspan="' + colspan + '" class="text-center text-muted-2 py-4">' +
      '<span class="spinner-border spinner-border-sm me-2"></span>Loading...</td></tr>';
  }

  function emptyRow(colspan, title, message) {
    return '<tr><td colspan="' + colspan + '">' + UI.emptyState(title, message) + "</td></tr>";
  }

  function debounced(fn, wait) {
    return UI.debounce(fn, wait || 350);
  }

  function clearInvalid(form) {
    UI.qsa(".is-invalid", form).forEach(function (el) { el.classList.remove("is-invalid"); });
  }

  function markInvalid(form, field) {
    const el = form.elements[field];
    if (el) el.classList.add("is-invalid");
  }

  function applyFieldErrors(form, error) {
    const payload = error && error.payload;
    if (!payload || !payload.fieldErrors) return;
    Object.keys(payload.fieldErrors).forEach(function (field) { markInvalid(form, field); });
  }

  function fileSafe(value) {
    return String(value || "export").replace(/[^A-Za-z0-9._-]+/g, "-");
  }

  function todayIso() {
    return UI.todayIso();
  }

  function daysAgoIso(days) {
    return UI.daysAgoIso(days);
  }

  window.Page = {
    role: role,
    isStudent: isStudent,
    isInstructor: isInstructor,
    isAdmin: isAdmin,
    isSystem: isSystem,
    can: can,
    query: query,
    options: options,
    fillSelect: fillSelect,
    subjects: subjects,
    instructors: instructors,
    classrooms: classrooms,
    students: students,
    schedules: schedules,
    clearCache: clearCache,
    scheduleLabel: scheduleLabel,
    detailItem: detailItem,
    detailGrid: detailGrid,
    showError: showError,
    success: success,
    loadingRow: loadingRow,
    emptyRow: emptyRow,
    debounced: debounced,
    clearInvalid: clearInvalid,
    markInvalid: markInvalid,
    applyFieldErrors: applyFieldErrors,
    fileSafe: fileSafe,
    todayIso: todayIso,
    daysAgoIso: daysAgoIso
  };
})();
