/* CampusLink - authentication pages (login, register, forgot, reset) */
(function () {
  "use strict";

  const CL = window.CampusLink;
  const api = CL.api;
  const Session = CL.Session;
  const page = document.body.getAttribute("data-auth-page");

  const yearEl = document.getElementById("authYear");
  if (yearEl) yearEl.textContent = String(new Date().getFullYear());

  function alertBox(html, type) {
    const el = document.getElementById("authAlert");
    if (!el) return;
    if (!html) { el.innerHTML = ""; return; }
    el.innerHTML = '<div class="alert alert-' + (type || "danger") + ' py-2" style="font-size:.83rem;">' +
      UI.escapeHtml(html) + '</div>';
  }

  function safeNext() {
    const next = new URLSearchParams(location.search).get("next");
    if (next && /^\/pages\/[A-Za-z0-9._-]+\.html$/.test(next)) return next;
    return "/pages/dashboard.html";
  }

  function redirectAfterLogin() {
    location.replace(safeNext());
  }

  function validate(form) {
    form.classList.add("was-validated");
    return form.checkValidity();
  }

  async function loadBranding() {
    const settings = await CL.loadPublicSettings();
    const institution = document.getElementById("authInstitution");
    const ay = document.getElementById("authAy");
    if (institution && settings && settings.institutionName) institution.textContent = settings.institutionName;
    if (ay && settings && settings.academicYear) ay.textContent = settings.academicYear;
    return settings;
  }

  if (page === "login") {
    const form = document.getElementById("loginForm");
    const submit = document.getElementById("loginSubmit");
    const toggle = document.getElementById("togglePassword");
    const password = document.getElementById("loginPassword");

    loadBranding();

    if (Session.isAuthenticated()) {
      api("/auth/me", { allowUnauthorized: true })
        .then(function () { redirectAfterLogin(); })
        .catch(function () { Session.clear(); });
    }

    if (toggle) {
      toggle.addEventListener("click", function () {
        const show = password.type === "password";
        password.type = show ? "text" : "password";
        toggle.textContent = show ? "Hide" : "Show";
      });
    }

    UI.qsa(".demo-account").forEach(function (button) {
      button.addEventListener("click", function () {
        document.getElementById("loginUsername").value = button.getAttribute("data-username");
        document.getElementById("loginPassword").value = button.getAttribute("data-password");
        document.getElementById("loginRole").value = "";
        UI.toast("Credentials filled. Click Sign in to continue.", "info", 2500);
      });
    });

    form.addEventListener("submit", async function (event) {
      event.preventDefault();
      alertBox("");
      if (!validate(form)) return;
      const data = UI.formToObject(form);
      UI.setLoading(submit, true, "Signing in...");
      try {
        const response = await api("/auth/login", {
          method: "POST", body: data, skipAuth: true, allowUnauthorized: true
        });
        Session.save(response);
        UI.toast("Welcome back, " + response.user.fullName + "!", "success", 2000);
        setTimeout(redirectAfterLogin, 350);
      } catch (error) {
        alertBox(error.message || "Unable to sign in.");
        UI.setLoading(submit, false);
      }
    });
  }

  if (page === "register") {
    const form = document.getElementById("registerForm");
    const submit = document.getElementById("registerSubmit");
    const notice = document.getElementById("registrationNotice");
    const roleSelect = document.getElementById("regRole");
    const studentFields = document.querySelectorAll(".reg-student-field");
    const instructorFields = document.querySelectorAll(".reg-instructor-field");

    function syncRoleFields() {
      const isInstructor = roleSelect && roleSelect.value === "INSTRUCTOR";
      studentFields.forEach(function (el) { el.classList.toggle("d-none", isInstructor); });
      instructorFields.forEach(function (el) { el.classList.toggle("d-none", !isInstructor); });
      var sn = document.getElementById("regStudentNumber");
      var prog = document.getElementById("regProgram");
      var yr = document.getElementById("regYear");
      var en = document.getElementById("regEmployeeNumber");
      var dept = document.getElementById("regDepartment");
      if (sn) sn.required = !isInstructor;
      if (prog) prog.required = !isInstructor;
      if (yr) yr.required = !isInstructor;
      if (en) en.required = isInstructor;
      if (dept) dept.required = isInstructor;
    }
    if (roleSelect) {
      roleSelect.addEventListener("change", syncRoleFields);
      syncRoleFields();
    }

    loadBranding().then(function (settings) {
      if (settings && settings.registrationEnabled === false) {
        notice.innerHTML = '<div class="alert alert-warning py-2" style="font-size:.83rem;">' +
          "Self-registration is currently disabled. Please contact the administrator.</div>";
        submit.disabled = true;
      }
    });

    form.addEventListener("submit", async function (event) {
      event.preventDefault();
      alertBox("");
      const password = document.getElementById("regPassword").value;
      const confirm = document.getElementById("regConfirm").value;
      if (!validate(form)) return;
      if (password !== confirm) {
        alertBox("The two password fields do not match.");
        return;
      }
      const data = UI.formToObject(form);
      delete data.confirmPassword;
      if (data.yearLevel) data.yearLevel = Number(data.yearLevel);
      else delete data.yearLevel;
      if (!data.role) data.role = "STUDENT";
      if (data.role !== "INSTRUCTOR") {
        delete data.employeeNumber; delete data.department; delete data.position;
        delete data.specialization; delete data.office; delete data.hireDate;
      } else {
        delete data.studentNumber; delete data.program; delete data.section;
        if (data.yearLevel) delete data.yearLevel;
        if (!data.hireDate) delete data.hireDate;
      }
      UI.setLoading(submit, true, "Creating account...");
      try {
        const response = await api("/auth/register", {
          method: "POST", body: data, skipAuth: true, allowUnauthorized: true
        });
        Session.save(response);
        UI.toast("Account created. Welcome to CampusLink!", "success", 2200);
        setTimeout(function () { location.replace("/pages/dashboard.html"); }, 400);
      } catch (error) {
        alertBox(error.message || "Unable to create your account.");
        UI.setLoading(submit, false);
      }
    });
  }

  if (page === "forgot") {
    const form = document.getElementById("forgotForm");
    const submit = document.getElementById("forgotSubmit");
    const result = document.getElementById("forgotResult");
    const message = document.getElementById("forgotMessage");
    const tokenWrap = document.getElementById("forgotTokenWrap");
    const tokenEl = document.getElementById("forgotToken");
    const resetLink = document.getElementById("forgotResetLink");

    form.addEventListener("submit", async function (event) {
      event.preventDefault();
      alertBox("");
      if (!validate(form)) return;
      UI.setLoading(submit, true, "Generating...");
      try {
        const response = await api("/auth/forgot-password", {
          method: "POST", body: UI.formToObject(form), skipAuth: true, allowUnauthorized: true
        });
        result.classList.remove("d-none");
        message.textContent = response.message || "If the email is registered, a reset token has been created.";
        if (response.resetToken) {
          tokenWrap.classList.remove("d-none");
          tokenEl.textContent = response.resetToken;
          resetLink.href = "/reset-password.html?token=" + encodeURIComponent(response.resetToken);
        } else {
          tokenWrap.classList.add("d-none");
        }
        UI.setLoading(submit, false);
      } catch (error) {
        alertBox(error.message || "Unable to process the request.");
        UI.setLoading(submit, false);
      }
    });
  }

  if (page === "reset") {
    const form = document.getElementById("resetForm");
    const submit = document.getElementById("resetSubmit");
    const tokenInput = document.getElementById("resetToken");
    const params = new URLSearchParams(location.search);
    if (params.get("token")) tokenInput.value = params.get("token");

    form.addEventListener("submit", async function (event) {
      event.preventDefault();
      alertBox("");
      const password = document.getElementById("resetPassword").value;
      const confirm = document.getElementById("resetConfirm").value;
      if (!validate(form)) return;
      if (password !== confirm) {
        alertBox("The two password fields do not match.");
        return;
      }
      UI.setLoading(submit, true, "Resetting...");
      try {
        await api("/auth/reset-password", {
          method: "POST",
          body: { token: tokenInput.value.trim(), newPassword: password },
          skipAuth: true, allowUnauthorized: true
        });
        alertBox("Your password has been reset. Redirecting to sign in...", "success");
        setTimeout(function () { location.replace("/index.html"); }, 1400);
      } catch (error) {
        alertBox(error.message || "Unable to reset the password.");
        UI.setLoading(submit, false);
      }
    });
  }
})();
