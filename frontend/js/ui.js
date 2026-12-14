/* CampusLink - UI helpers: formatting, toasts, modals, icons */
(function () {
  "use strict";

  const ICONS = {
    dashboard: '<path d="M3 3h7v7H3zM14 3h7v7h-7zM14 14h7v7h-7zM3 14h7v7H3z"/>',
    students: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>',
    instructors: '<path d="M20 7h-9M14 17H5M17 3a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z"/><circle cx="9" cy="9" r="2"/><path d="M9 13c-1.7 0-3 1.3-3 3"/>',
    subjects: '<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>',
    classrooms: '<path d="M3 21h18M5 21V7l8-4v18M19 21V11l-6-4"/><path d="M9 9v.01M9 12v.01M9 15v.01M9 18v.01"/>',
    schedules: '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>',
    enrollments: '<path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/><rect x="8" y="2" width="8" height="4" rx="1"/><path d="M9 14l2 2 4-4"/>',
    attendance: '<path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/>',
    grades: '<path d="M22 10L12 5 2 10l10 5 10-5z"/><path d="M6 12v5c0 1.7 2.7 3 6 3s6-1.3 6-3v-5"/><path d="M22 10v6"/>',
    announcements: '<path d="M3 11l18-5v12L3 13v-2z"/><path d="M11.6 16.8a3 3 0 1 1-5.8-1.6"/>',
    reports: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M16 13H8M16 17H8M10 9H8"/>',
    activity: '<path d="M22 12h-4l-3 9L9 3l-3 9H2"/>',
    users: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>',
    integration: '<path d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z"/><path d="M2 12h20M12 2a15 15 0 0 1 0 20 15 15 0 0 1 0-20z"/>',
    notifications: '<path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>',
    profile: '<circle cx="12" cy="8" r="4"/><path d="M4 20a8 8 0 0 1 16 0"/>',
    search: '<circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    edit: '<path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.1 2.1 0 0 1 3 3L12 15l-4 1 1-4z"/>',
    trash: '<path d="M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/><path d="M10 11v6M14 11v6"/>',
    eye: '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>',
    check: '<path d="M20 6L9 17l-5-5"/>',
    x: '<path d="M18 6L6 18M6 6l12 12"/>',
    download: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><path d="M7 10l5 5 5-5M12 15V3"/>',
    logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/>',
    menu: '<path d="M3 12h18M3 6h18M3 18h18"/>',
    clock: '<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>',
    refresh: '<path d="M23 4v6h-6M1 20v-6h6"/><path d="M3.5 9a9 9 0 0 1 14.9-3.4L23 10M1 14l4.6 4.4A9 9 0 0 0 20.5 15"/>',
    mail: '<rect x="2" y="4" width="20" height="16" rx="2"/><path d="M22 7l-10 6L2 7"/>',
    lock: '<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
    chevron: '<path d="M9 18l6-6-6-6"/>'
  };

  function icon(name, cls) {
    const path = ICONS[name] || ICONS.dashboard;
    return '<svg class="' + (cls ? "cl-icon " + cls : "cl-icon") + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + path + '</svg>';
  }

  function escapeHtml(value) {
    if (value === null || value === undefined) return "";
    return String(value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function parseDate(value) {
    if (!value) return null;
    if (value instanceof Date) return value;
    const text = String(value);
    const dateOnly = /^(\d{4})-(\d{2})-(\d{2})$/.exec(text);
    if (dateOnly) return new Date(Number(dateOnly[1]), Number(dateOnly[2]) - 1, Number(dateOnly[3]));
    const local = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?/.exec(text);
    if (local) {
      return new Date(Number(local[1]), Number(local[2]) - 1, Number(local[3]),
        Number(local[4]), Number(local[5]), Number(local[6] || 0));
    }
    const d = new Date(text);
    return isNaN(d.getTime()) ? null : d;
  }

  function fmtDate(value, fallback) {
    const d = parseDate(value);
    if (!d) return fallback || "—";
    return d.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" });
  }

  function fmtDateTime(value, fallback) {
    const d = parseDate(value);
    if (!d) return fallback || "—";
    return d.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" }) +
      " · " + d.toLocaleTimeString("en-US", { hour: "numeric", minute: "2-digit" });
  }

  function fmtTime(value) {
    if (!value) return "—";
    const d = parseDate("2000-01-01T" + value);
    if (!d || isNaN(d.getTime())) return value;
    return d.toLocaleTimeString("en-US", { hour: "numeric", minute: "2-digit" });
  }

  function relativeTime(value) {
    const d = parseDate(value);
    if (!d) return "—";
    const diff = Date.now() - d.getTime();
    const minute = 60000, hour = 3600000, day = 86400000;
    if (diff < minute) return "just now";
    if (diff < hour) return Math.floor(diff / minute) + "m ago";
    if (diff < day) return Math.floor(diff / hour) + "h ago";
    if (diff < 7 * day) return Math.floor(diff / day) + "d ago";
    return fmtDate(value);
  }

  function initials(name) {
    if (!name) return "?";
    const parts = String(name).trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return "?";
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }

  function avatar(user, extraClass) {
    const name = user && (user.fullName || user.username) ? String(user.fullName || user.username) : "";
    const photo = user && user.profilePhoto ? String(user.profilePhoto) : "";
    const cls = "avatar" + (extraClass ? " " + extraClass : "");
    if (photo) {
      return '<span class="' + cls + ' avatar-photo">' +
        '<img src="' + escapeHtml(photo) + '" alt="' + escapeHtml(name || "Profile photo") + '"></span>';
    }
    return '<span class="' + cls + '">' + escapeHtml(initials(name)) + '</span>';
  }

  function cssStatus(value) {
    const v = String(value || "").toUpperCase();
    if (["ACTIVE", "ENROLLED", "PUBLISHED", "PRESENT", "PASSED", "UP", "CONSUMED", "COMPLETED", "SUCCESS"].indexOf(v) >= 0) return "green";
    if (["INACTIVE", "ABSENT", "FAILED", "LOCKED", "DROPPED", "DOWN", "ERROR", "ARCHIVED"].indexOf(v) >= 0) return "red";
    if (["LATE", "PENDING", "DRAFT", "INCOMPLETE", "HIGH", "WARNING", "PUBLISHED_PENDING"].indexOf(v) >= 0) return "amber";
    if (["EXCUSED", "NORMAL", "PUBLISHED"].indexOf(v) >= 0) return "blue";
    if (["URGENT"].indexOf(v) >= 0) return "red";
    if (["SYSTEM_ADMIN", "ADMIN", "INSTRUCTOR", "STUDENT"].indexOf(v) >= 0) return "violet";
    if (["FALLBACK_PROCESSED", "PUBLISHED"].indexOf(v) >= 0) return "teal";
    return "gray";
  }

  function badge(value, extra) {
    if (value === null || value === undefined || value === "") return '<span class="text-muted-2">—</span>';
    return '<span class="badge-soft ' + cssStatus(value) + ' ' + (extra || "") + '">' + escapeHtml(value) + '</span>';
  }

  function prettyEnum(value) {
    if (!value) return "—";
    return String(value).replace(/_/g, " ").replace(/\b\w/g, function (c) { return c.toUpperCase(); });
  }

  function qs(selector, scope) { return (scope || document).querySelector(selector); }
  function qsa(selector, scope) { return Array.prototype.slice.call((scope || document).querySelectorAll(selector)); }

  function debounce(fn, wait) {
    let timer = null;
    return function () {
      const args = arguments, ctx = this;
      clearTimeout(timer);
      timer = setTimeout(function () { fn.apply(ctx, args); }, wait || 300);
    };
  }

  function toast(message, type, timeout) {
    let stack = qs("#toastStack");
    if (!stack) {
      stack = document.createElement("div");
      stack.id = "toastStack";
      stack.className = "toast-stack";
      document.body.appendChild(stack);
    }
    const el = document.createElement("div");
    el.className = "cl-toast " + (type || "info");
    el.innerHTML = '<div class="toast-body-text">' + escapeHtml(message) + '</div>' +
      '<button type="button" class="toast-close" aria-label="Close">&times;</button>';
    stack.appendChild(el);
    const remove = function () {
      el.style.opacity = "0";
      el.style.transition = "opacity .2s ease";
      setTimeout(function () { el.remove(); }, 220);
    };
    el.querySelector(".toast-close").addEventListener("click", remove);
    setTimeout(remove, timeout || 4200);
  }

  function emptyState(title, message) {
    return '<div class="empty-state">' + icon("search") +
      '<h4>' + escapeHtml(title || "No records found") + '</h4>' +
      '<p>' + escapeHtml(message || "Try adjusting your filters or add a new record.") + '</p></div>';
  }

  function setLoading(button, loading, loadingText) {
    if (!button) return;
    if (loading) {
      button.dataset.originalHtml = button.innerHTML;
      button.disabled = true;
      button.innerHTML = '<span class="spinner-border spinner-border-sm me-1" role="status" aria-hidden="true"></span>' +
        escapeHtml(loadingText || "Working...");
    } else {
      button.disabled = false;
      if (button.dataset.originalHtml) button.innerHTML = button.dataset.originalHtml;
    }
  }

  let confirmResolver = null;

  function ensureConfirmModal() {
    if (qs("#clConfirmModal")) return;
    const wrapper = document.createElement("div");
    wrapper.innerHTML =
      '<div class="modal fade" id="clConfirmModal" tabindex="-1" aria-hidden="true">' +
      '  <div class="modal-dialog modal-dialog-centered modal-sm">' +
      '    <div class="modal-content">' +
      '      <div class="modal-body text-center pt-4">' +
      '        <div class="d-inline-grid mb-2" id="clConfirmIcon"></div>' +
      '        <h5 class="modal-title mb-1" id="clConfirmTitle">Are you sure?</h5>' +
      '        <p class="text-muted-2 small mb-0" id="clConfirmMessage"></p>' +
      '      </div>' +
      '      <div class="modal-footer justify-content-center border-0 pt-2 pb-3">' +
      '        <button type="button" class="btn btn-light btn-sm px-3" data-bs-dismiss="modal" id="clConfirmCancel">Cancel</button>' +
      '        <button type="button" class="btn btn-primary btn-sm px-3" id="clConfirmOk">Confirm</button>' +
      '      </div>' +
      '    </div>' +
      '  </div>' +
      '</div>';
    document.body.appendChild(wrapper.firstElementChild);
    const modalEl = qs("#clConfirmModal");
    modalEl.addEventListener("hidden.bs.modal", function () {
      if (confirmResolver) { confirmResolver(false); confirmResolver = null; }
    });
    qs("#clConfirmOk").addEventListener("click", function () {
      if (confirmResolver) { confirmResolver(true); confirmResolver = null; }
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
    });
  }

  function confirmAction(options) {
    ensureConfirmModal();
    const opts = options || {};
    qs("#clConfirmTitle").textContent = opts.title || "Are you sure?";
    qs("#clConfirmMessage").textContent = opts.message || "This action cannot be undone.";
    qs("#clConfirmOk").textContent = opts.confirmText || "Confirm";
    qs("#clConfirmOk").className = "btn btn-sm px-3 " + (opts.danger === false ? "btn-primary" : "btn-danger");
    const iconEl = qs("#clConfirmIcon");
    iconEl.className = "d-inline-grid mb-2";
    iconEl.style.cssText = "width:52px;height:52px;place-items:center;border-radius:50%;background:" +
      (opts.danger === false ? "#eff6ff" : "#fef2f2") + ";color:" + (opts.danger === false ? "#2563eb" : "#dc2626");
    iconEl.innerHTML = icon(opts.danger === false ? "check" : "trash");
    const modal = bootstrap.Modal.getOrCreateInstance(qs("#clConfirmModal"));
    return new Promise(function (resolve) {
      confirmResolver = resolve;
      modal.show();
    });
  }

  function openModal(id) { bootstrap.Modal.getOrCreateInstance(qs("#" + id)).show(); }
  function closeModal(id) { bootstrap.Modal.getOrCreateInstance(qs("#" + id)).hide(); }

  function formToObject(form) {
    const result = {};
    const data = new FormData(form);
    data.forEach(function (value, key) {
      const text = typeof value === "string" ? value.trim() : value;
      if (text === "") return;
      result[key] = text;
    });
    return result;
  }

  function fillForm(form, values) {
    Array.prototype.forEach.call(form.elements, function (el) {
      if (!el.name) return;
      const value = values ? values[el.name] : undefined;
      if (el.type === "checkbox") { el.checked = Boolean(value); return; }
      el.value = value === null || value === undefined ? "" : value;
    });
  }

  function todayIso() {
    const d = new Date();
    return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
  }

  function daysAgoIso(days) {
    const d = new Date();
    d.setDate(d.getDate() - (days || 30));
    return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
  }

  function number(value, digits) {
    if (value === null || value === undefined || value === "") return "—";
    const n = Number(value);
    if (isNaN(n)) return "—";
    return n.toFixed(digits === undefined ? 2 : digits);
  }

  function chartColors(count) {
    const palette = ["#2563eb", "#0d9488", "#f59e0b", "#8b5cf6", "#ef4444", "#06b6d4", "#84cc16", "#f97316"];
    const out = [];
    for (let i = 0; i < count; i++) out.push(palette[i % palette.length]);
    return out;
  }

  function makeChart(canvas, config) {
    if (!canvas) return null;
    if (window.Chart && Chart.getChart(canvas)) Chart.getChart(canvas).destroy();
    if (!window.Chart) return null;
    return new Chart(canvas, config);
  }

  window.UI = {
    icon: icon,
    escapeHtml: escapeHtml,
    fmtDate: fmtDate,
    fmtDateTime: fmtDateTime,
    fmtTime: fmtTime,
    relativeTime: relativeTime,
    initials: initials,
    avatar: avatar,
    badge: badge,
    cssStatus: cssStatus,
    prettyEnum: prettyEnum,
    qs: qs,
    qsa: qsa,
    debounce: debounce,
    toast: toast,
    emptyState: emptyState,
    setLoading: setLoading,
    confirm: confirmAction,
    openModal: openModal,
    closeModal: closeModal,
    formToObject: formToObject,
    fillForm: fillForm,
    todayIso: todayIso,
    daysAgoIso: daysAgoIso,
    number: number,
    chartColors: chartColors,
    makeChart: makeChart
  };
})();
