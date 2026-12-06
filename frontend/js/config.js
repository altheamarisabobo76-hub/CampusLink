/* CampusLink - API client, session and shared helpers */
(function () {
  "use strict";

  const API_BASE = window.CAMPUSLINK_API_BASE || "/api";
  const TOKEN_KEY = "campuslink.token";
  const USER_KEY = "campuslink.user";
  const SETTINGS_KEY = "campuslink.publicSettings";

  const Session = {
    token() {
      try { return localStorage.getItem(TOKEN_KEY) || ""; } catch (e) { return ""; }
    },
    user() {
      try {
        const raw = localStorage.getItem(USER_KEY);
        return raw ? JSON.parse(raw) : null;
      } catch (e) { return null; }
    },
    save(loginResponse) {
      if (!loginResponse || !loginResponse.token) return;
      try {
        localStorage.setItem(TOKEN_KEY, loginResponse.token);
        localStorage.setItem(USER_KEY, JSON.stringify(loginResponse.user || {}));
      } catch (e) { /* storage disabled */ }
    },
    setUser(user) {
      try { localStorage.setItem(USER_KEY, JSON.stringify(user || {})); } catch (e) { /* ignore */ }
    },
    clear() {
      try {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        localStorage.removeItem(SETTINGS_KEY);
      } catch (e) { /* ignore */ }
    },
    isAuthenticated() { return Boolean(Session.token()); },
    role() { const u = Session.user(); return u ? u.role : ""; },
    isStudent() { return Session.role() === "STUDENT"; },
    isInstructor() { return Session.role() === "INSTRUCTOR"; },
    isAdmin() { return Session.role() === "ADMIN"; },
    isSystemAdmin() { return Session.role() === "SYSTEM_ADMIN"; },
    isAcademicAdmin() { return Session.isAdmin() || Session.isSystemAdmin(); }
  };

  class ApiError extends Error {
    constructor(message, status, payload) {
      super(message);
      this.name = "ApiError";
      this.status = status;
      this.payload = payload;
    }
  }

  function extractMessage(payload, fallback) {
    if (!payload) return fallback;
    if (typeof payload === "string") return payload;
    if (payload.message) return payload.message;
    if (payload.error) return payload.error;
    if (payload.fieldErrors && typeof payload.fieldErrors === "object") {
      const first = Object.values(payload.fieldErrors)[0];
      if (first) return String(first);
    }
    if (payload.errors && typeof payload.errors === "object") {
      const first = Object.values(payload.errors)[0];
      if (first) return String(first);
    }
    return fallback;
  }

  async function api(path, options) {
    const opts = options || {};
    const headers = Object.assign({ Accept: "application/json" }, opts.headers || {});
    const token = Session.token();
    if (token && !opts.skipAuth) headers.Authorization = "Bearer " + token;

    let body = opts.body;
    if (body !== undefined && body !== null && !(body instanceof FormData) && typeof body !== "string") {
      headers["Content-Type"] = "application/json";
      body = JSON.stringify(body);
    }

    let response;
    try {
      response = await fetch(API_BASE + path, {
        method: opts.method || "GET",
        headers: headers,
        body: body
      });
    } catch (networkError) {
      throw new ApiError("Cannot reach the CampusLink server. Make sure the backend is running on http://localhost:8080.", 0, null);
    }

    if (response.status === 401 && !opts.allowUnauthorized) {
      const wasAuthenticated = Session.isAuthenticated();
      Session.clear();
      if (wasAuthenticated && !/index\.html$|\/$/.test(location.pathname)) {
        const next = encodeURIComponent(location.pathname.replace(/^.*\/frontend\//, "") + location.search);
        location.replace("/index.html?next=" + next);
      }
      throw new ApiError("Your session has expired. Please sign in again.", 401, null);
    }

    if (response.status === 204) return null;

    const contentType = response.headers.get("content-type") || "";
    let payload = null;
    if (contentType.indexOf("application/json") >= 0) {
      try { payload = await response.json(); } catch (e) { payload = null; }
    } else if (opts.rawResponse) {
      payload = await response;
    } else {
      try { payload = await response.text(); } catch (e) { payload = null; }
    }

    if (!response.ok) {
      throw new ApiError(extractMessage(payload, "Request failed (" + response.status + ")."), response.status, payload);
    }
    return payload;
  }

  async function download(path, fallbackName) {
    const token = Session.token();
    let response;
    try {
      response = await fetch(API_BASE + path, {
        headers: token ? { Authorization: "Bearer " + token } : {}
      });
    } catch (e) {
      throw new ApiError("Cannot reach the CampusLink server.", 0, null);
    }
    if (!response.ok) {
      let message = "Export failed (" + response.status + ").";
      try {
        const payload = await response.json();
        message = extractMessage(payload, message);
      } catch (e) { /* ignore */ }
      throw new ApiError(message, response.status, null);
    }
    const blob = await response.blob();
    let filename = fallbackName || "campuslink-export";
    const disposition = response.headers.get("content-disposition") || "";
    const match = /filename\*?=(?:UTF-8''|")?([^\";]+)/i.exec(disposition);
    if (match && match[1]) filename = decodeURIComponent(match[1].replace(/"/g, ""));
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(function () { URL.revokeObjectURL(url); }, 1500);
  }

  function publicSettings() {
    try {
      const raw = localStorage.getItem(SETTINGS_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch (e) { return null; }
  }

  async function loadPublicSettings(force) {
    const cached = publicSettings();
    if (cached && !force) return cached;
    try {
      const settings = await api("/public/settings", { skipAuth: true, allowUnauthorized: true });
      try { localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings)); } catch (e) { /* ignore */ }
      return settings;
    } catch (e) {
      return cached || { institutionName: "CampusLink", registrationEnabled: true };
    }
  }

  window.CampusLink = {
    API_BASE: API_BASE,
    Session: Session,
    ApiError: ApiError,
    api: api,
    download: download,
    publicSettings: publicSettings,
    loadPublicSettings: loadPublicSettings
  };

  window.api = api;
  window.Session = Session;
})();
