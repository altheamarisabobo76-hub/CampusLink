/* CampusLink - my profile */
(function () {
  "use strict";

  const api = window.CampusLink.api;
  const Session = window.CampusLink.Session;
  const identityEl = document.getElementById("profileIdentity");
  const recordEl = document.getElementById("profileRecord");
  const form = document.getElementById("profileForm");
  const passwordForm = document.getElementById("passwordForm");
  const photoPreviewEl = document.getElementById("profilePhotoPreview");
  const photoInput = document.getElementById("profilePhotoInput");
  const photoRemoveBtn = document.getElementById("profilePhotoRemove");
  const photoHelp = document.getElementById("profilePhotoHelp");
  let me = null;
  let student = null;
  let instructor = null;
  let pendingPhoto;

  const PHOTO_HELP = "PNG, JPEG or WebP up to 5 MB. Images are resized to 256 x 256.";

  function isStudent() { return me && me.role === "STUDENT"; }
  function isInstructor() { return me && me.role === "INSTRUCTOR"; }

  function currentPhoto() {
    return pendingPhoto === undefined ? me.profilePhoto : pendingPhoto;
  }

  function renderPhoto() {
    const photo = currentPhoto();
    photoPreviewEl.innerHTML = UI.avatar({ fullName: me.fullName, profilePhoto: photo }, "avatar-lg");
    photoRemoveBtn.classList.toggle("d-none", !photo);
  }

  function resetPhoto() {
    pendingPhoto = undefined;
    photoInput.value = "";
    photoHelp.textContent = PHOTO_HELP;
    renderPhoto();
  }

  function renderIdentity() {
    identityEl.innerHTML =
      '<div class="d-flex justify-content-center mb-2">' + UI.avatar(me, "avatar-lg") + "</div>" +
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
    resetPhoto();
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

  photoInput.addEventListener("change", function () {
    const file = photoInput.files && photoInput.files[0];
    if (!file) return;
    if (!/^image\/(png|jpeg|webp)$/i.test(file.type)) {
      photoHelp.textContent = "Choose a PNG, JPEG or WebP image.";
      photoInput.value = "";
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      photoHelp.textContent = "That image is larger than 5 MB. Choose a smaller file.";
      photoInput.value = "";
      return;
    }
    const reader = new FileReader();
    reader.onload = function () {
      const image = new Image();
      image.onload = function () {
        const size = 256;
        const canvas = document.createElement("canvas");
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext("2d");
        ctx.fillStyle = "#ffffff";
        ctx.fillRect(0, 0, size, size);
        const scale = Math.max(size / image.width, size / image.height);
        const width = image.width * scale;
        const height = image.height * scale;
        ctx.drawImage(image, (size - width) / 2, (size - height) / 2, width, height);
        pendingPhoto = canvas.toDataURL("image/jpeg", 0.85);
        renderPhoto();
        photoHelp.textContent = "Photo ready. Click Save profile to upload it.";
      };
      image.onerror = function () {
        photoHelp.textContent = "That image could not be read. Try a different file.";
        photoInput.value = "";
      };
      image.src = reader.result;
    };
    reader.onerror = function () {
      photoHelp.textContent = "That image could not be read. Try a different file.";
      photoInput.value = "";
    };
    reader.readAsDataURL(file);
  });

  photoRemoveBtn.addEventListener("click", function () {
    pendingPhoto = null;
    photoInput.value = "";
    renderPhoto();
    photoHelp.textContent = "Photo will be removed when you save your profile.";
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
    if (pendingPhoto !== undefined) {
      body.profilePhoto = pendingPhoto === null ? "" : pendingPhoto;
    }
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
