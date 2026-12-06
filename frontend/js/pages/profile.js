/* CampusLink - my profile */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const Session = window.CampusLink.Session;
  const identityEl = document.getElementById("profileIdentity");
  const recordEl = document.getElementById("profileRecord");
  const form = document.getElementById("profileForm");
  const passwordForm = document.getElementById("passwordForm");
  let me = null;
  let student = null;
  let instructor = null;

  function isStudent() { return me && me.role === "STUDENT"; }
  function isInstructor() { return me && me.role === "INSTRUCTOR"; }

  function renderIdentity() {
    identityEl.innerHTML =
      '<div class="avatar avatar-lg mx-auto mb-2">' + UI.initials(me.fullName) + "</div>" +
      '<h3 style="font-size:1.05rem;font-weight:750;margin-bottom:.15rem;">' + UI.escapeHtml(me.fullName) + "</h3>" +
      '<div class="text-muted-2" style="font-size:.82rem;">@' + UI.escapeHtml(me.username) + "</div>" +
      '<div class="d-flex justify-content-center gap-2 mt-2">' + UI.badge(me.role) + UI.badge(me.status) + "</div>";
  }

  function renderRecord() {
    const items = [
      Page.detailItem("Email", UI.escapeHtml(me.email)),
      Page.detailItem("Phone", UI.escapeHtml(me.phone || "—")),
      Page.detailItem("Role", UI.escapeHtml(UI.prettyEnum(me.role))),
      Page.detailItem("Account status", UI.badge(me.status))
    ];
    if (isStudent() && student) {
      items.push(Page.detailItem("Student number", UI.escapeHtml(student.studentNumber)));
      items.push(Page.detailItem("Program", UI.escapeHtml(student.program)));
      items.push(Page.detailItem("Year &amp; section", UI.escapeHtml("Year " + student.yearLevel + (student.section ? " · " + student.section : ""))));
      items.push(Page.detailItem("Enrollment", UI.badge(student.enrollmentStatus)));
      items.push(Page.detailItem("Date of birth", student.dateOfBirth ? UI.escapeHtml(UI.fmtDate(student.dateOfBirth)) : "—"));
      items.push(Page.detailItem("Gender", UI.escapeHtml(student.gender || "—")));
      items.push(Page.detailItem("Address", UI.escapeHtml(student.address || "—"), true));
      items.push(Page.detailItem("Guardian", UI.escapeHtml(student.guardianName || "—")));
      items.push(Page.detailItem("Guardian phone", UI.escapeHtml(student.guardianPhone || "—")));
    }
    if (isInstructor() && instructor) {
      items.push(Page.detailItem("Employee number", UI.escapeHtml(instructor.employeeNumber)));
      items.push(Page.detailItem("Department", UI.escapeHtml(instructor.department)));
      items.push(Page.detailItem("Position", UI.escapeHtml(instructor.position || "—")));
      items.push(Page.detailItem("Specialization", UI.escapeHtml(instructor.specialization || "—")));
      items.push(Page.detailItem("Office", UI.escapeHtml(instructor.office || "—")));
      items.push(Page.detailItem("Hire date", instructor.hireDate ? UI.escapeHtml(UI.fmtDate(instructor.hireDate)) : "—"));
    }
    recordEl.innerHTML = Page.detailGrid(items);
  }

  function fill() {
    document.getElementById("profileFullName").value = me.fullName || "";
    document.getElementById("profileEmail").value = me.email || "";
    document.getElementById("profilePhone").value = me.phone || "";
    document.getElementById("profileUsername").value = me.username || "";

    document.getElementById("studentFields").classList.toggle("d-none", !isStudent());
    document.getElementById("instructorFields").classList.toggle("d-none", !isInstructor());

    if (isStudent() && student) {
      document.getElementById("profileAddress").value = student.address || "";
      document.getElementById("profileGuardianName").value = student.guardianName || "";
      document.getElementById("profileGuardianPhone").value = student.guardianPhone || "";
    }
    if (isInstructor() && instructor) {
      document.getElementById("profileSpecialization").value = instructor.specialization || "";
      document.getElementById("profileOffice").value = instructor.office || "";
    }
    Page.clearInvalid(form);
    document.getElementById("profileFormAlert").innerHTML = "";
  }

  function renderAll() {
    renderIdentity();
    renderRecord();
    fill();
  }

  async function loadExtras() {
    student = null;
    instructor = null;
    try {
      if (isStudent()) student = await api("/students/me");
      if (isInstructor() && me.instructorId) instructor = await api("/instructors/" + me.instructorId);
    } catch (error) {
      Page.showError(error);
    }
    renderAll();
  }

  form.addEventListener("reset", function (event) {
    event.preventDefault();
    fill();
  });

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    Page.clearInvalid(form);
    document.getElementById("profileFormAlert").innerHTML = "";
    if (!form.checkValidity()) {
      form.classList.add("was-validated");
      return;
    }
    const body = {
      fullName: document.getElementById("profileFullName").value.trim(),
      email: document.getElementById("profileEmail").value.trim(),
      phone: document.getElementById("profilePhone").value.trim()
    };
    if (isStudent()) {
      body.address = document.getElementById("profileAddress").value.trim();
      body.guardianName = document.getElementById("profileGuardianName").value.trim();
      body.guardianPhone = document.getElementById("profileGuardianPhone").value.trim();
    }
    if (isInstructor()) {
      body.specialization = document.getElementById("profileSpecialization").value.trim();
      body.office = document.getElementById("profileOffice").value.trim();
    }

    const save = document.getElementById("profileSaveBtn");
    UI.setLoading(save, true, "Saving...");
    try {
      const updated = await api("/auth/profile", { method: "PUT", body: body });
      me = updated;
      Session.setUser(updated);
      Page.success("Profile updated.");
      await loadExtras();
      setTimeout(function () { location.reload(); }, 900);
    } catch (error) {
      document.getElementById("profileFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(form, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  passwordForm.addEventListener("submit", async function (event) {
    event.preventDefault();
    document.getElementById("passwordFormAlert").innerHTML = "";
    const current = document.getElementById("currentPassword").value;
    const next = document.getElementById("newPassword").value;
    const confirm = document.getElementById("confirmPassword").value;
    Page.clearInvalid(passwordForm);
    if (!current || next.length < 8) {
      document.getElementById("passwordFormAlert").innerHTML =
        '<div class="alert alert-warning py-2" style="font-size:.82rem;">Enter your current password and a new password of at least 8 characters.</div>';
      return;
    }
    if (next !== confirm) {
      document.getElementById("passwordFormAlert").innerHTML =
        '<div class="alert alert-warning py-2" style="font-size:.82rem;">The new passwords do not match.</div>';
      return;
    }
    const save = document.getElementById("passwordSaveBtn");
    UI.setLoading(save, true, "Changing...");
    try {
      await api("/auth/change-password", { method: "POST", body: { currentPassword: current, newPassword: next } });
      Page.success("Password changed successfully.");
      passwordForm.reset();
    } catch (error) {
      document.getElementById("passwordFormAlert").innerHTML =
        '<div class="alert alert-danger py-2" style="font-size:.82rem;">' + UI.escapeHtml(error.message) + "</div>";
      Page.applyFieldErrors(passwordForm, error);
    } finally {
      UI.setLoading(save, false);
    }
  });

  App.initPage(async function (user) {
    me = user;
    await loadExtras();
  });
})();
