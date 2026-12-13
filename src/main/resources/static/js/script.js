(() => {
  const SESSION_KEY = "ayurcare_patient_session_v1";

  // Panels & navigation elements
  const stepForm = document.getElementById("step-form");
  const stepOtp = document.getElementById("step-otp");
  const stepSuccess = document.getElementById("step-success");

  const navLoginBtn = document.getElementById("nav-login-btn");
  const navUserPill = document.getElementById("nav-user-pill");
  const navUserAvatar = document.getElementById("nav-user-avatar");
  const navUserName = document.getElementById("nav-user-name");
  const logoutBtn = document.getElementById("logout-btn");
  const logoutCardBtn = document.getElementById("logout-card-btn");

  // Form elements
  const appointmentForm = document.getElementById("appointment-form");
  const getOtpBtn = document.getElementById("get-otp-btn");
  const dateInput = document.getElementById("appointmentDate");
  const phoneInput = document.getElementById("phone");
  const departmentSelect = document.getElementById("department");

  // OTP elements
  const backToFormBtn = document.getElementById("back-to-form-btn");
  const maskedPhoneEl = document.getElementById("masked-phone");
  const demoOtpInlineEl = document.getElementById("demo-otp-inline");
  const autofillOtpBtn = document.getElementById("autofill-otp-btn");
  const otpForm = document.getElementById("otp-form");
  const otpBoxes = Array.from(document.querySelectorAll(".otp-box"));
  const errOtpEl = document.getElementById("err-otp");
  const otpTimerText = document.getElementById("otp-timer-text");
  const otpCountdownEl = document.getElementById("otp-countdown");
  const resendOtpBtn = document.getElementById("resend-otp-btn");

  // WhatsApp Toast elements
  const waToast = document.getElementById("wa-toast");
  const waToastCode = document.getElementById("wa-toast-code");
  const waToastClose = document.getElementById("wa-toast-close");

  // Success / Portal summary elements
  const confGreetingName = document.getElementById("conf-greeting-name");
  const confBookingId = document.getElementById("conf-booking-id");
  const confPatient = document.getElementById("conf-patient");
  const confDepartment = document.getElementById("conf-department");
  const confDatetime = document.getElementById("conf-datetime");
  const confPhone = document.getElementById("conf-phone");
  const confEmail = document.getElementById("conf-email");
  const bookAnotherBtn = document.getElementById("book-another-btn");

  // State
  let pendingBooking = null;
  let activeOtp = "";
  let countdownInterval = null;
  let toastTimeout = null;

  function getTodayISO() {
    const now = new Date();
    const offsetMs = now.getTimezoneOffset() * 60000;
    return new Date(now.getTime() - offsetMs).toISOString().split("T")[0];
  }

  function formatDisplayDate(isoDate) {
    if (!isoDate) return "";
    const [year, month, day] = isoDate.split("-").map(Number);
    const date = new Date(year, month - 1, day);
    return date.toLocaleDateString("en-US", {
      weekday: "short",
      month: "short",
      day: "numeric",
      year: "numeric",
    });
  }

  function showPanel(panel) {
    stepForm.hidden = panel !== stepForm;
    stepOtp.hidden = panel !== stepOtp;
    stepSuccess.hidden = panel !== stepSuccess;
  }

  function maskPhone(countryCode, rawNumber) {
    const clean = rawNumber.replace(/\D/g, "");
    const tail = clean.slice(-4);
    const stars = "*".repeat(Math.max(clean.length - 4, 4));
    return `${countryCode} ${stars}${tail}`;
  }

  function generateOtp() {
    return String(Math.floor(100000 + Math.random() * 900000));
  }

  function generateBookingId() {
    const num = Math.floor(1000 + Math.random() * 9000);
    return `AC-${num}`;
  }

  function setFieldError(id, message) {
    const errEl = document.getElementById(`err-${id}`);
    const inputEl = document.getElementById(id);
    if (errEl) errEl.textContent = message;
    if (inputEl) {
      inputEl.classList.toggle("input-invalid", Boolean(message));
    }
  }

  function clearAllErrors() {
    ["fullName", "email", "phone", "age", "gender", "department", "appointmentDate", "timeSlot", "waConsent"].forEach(
      (id) => setFieldError(id, "")
    );
    errOtpEl.textContent = "";
  }

  function validateBookingForm() {
    clearAllErrors();
    let valid = true;

    const fullName = document.getElementById("fullName").value.trim();
    const email = document.getElementById("email").value.trim();
    const countryCode = document.getElementById("countryCode").value;
    const phoneDigits = phoneInput.value.replace(/\D/g, "");
    const ageRaw = document.getElementById("age").value.trim();
    const age = Number(ageRaw);
    const gender = document.getElementById("gender").value;
    const department = departmentSelect.value;
    const appointmentDate = dateInput.value;
    const timeSlot = document.getElementById("timeSlot").value;
    const symptoms = document.getElementById("symptoms").value.trim();
    const waConsent = document.getElementById("waConsent").checked;

    if (fullName.length < 2) {
      setFieldError("fullName", "Please enter the patient's full name.");
      valid = false;
    }

    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
    if (!emailPattern.test(email)) {
      setFieldError("email", "Enter a valid email address.");
      valid = false;
    }

    if (phoneDigits.length < 7 || phoneDigits.length > 15) {
      setFieldError("phone", "Enter a valid 7–15 digit WhatsApp number.");
      valid = false;
    }

    if (ageRaw === "" || Number.isNaN(age) || age < 0 || age > 120) {
      setFieldError("age", "Enter a valid age (0–120).");
      valid = false;
    }

    if (!gender) {
      setFieldError("gender", "Select gender.");
      valid = false;
    }

    if (!department) {
      setFieldError("department", "Choose an Ayurvedic consultation type.");
      valid = false;
    }

    if (!appointmentDate || appointmentDate < getTodayISO()) {
      setFieldError("appointmentDate", "Select today or an upcoming date.");
      valid = false;
    }

    if (!timeSlot) {
      setFieldError("timeSlot", "Select a time slot.");
      valid = false;
    }

    if (!waConsent) {
      setFieldError("waConsent", "Please allow WhatsApp OTP delivery to continue.");
      valid = false;
    }

    if (!valid) return null;

    return {
      fullName,
      email,
      countryCode,
      phoneDigits,
      fullPhone: `${countryCode} ${phoneDigits}`,
      age,
      gender,
      department,
      appointmentDate,
      timeSlot,
      symptoms,
    };
  }

  function showWhatsAppToast(code) {
    clearTimeout(toastTimeout);
    waToastCode.textContent = code;
    waToast.hidden = false;
    toastTimeout = setTimeout(() => {
      waToast.hidden = true;
    }, 10000);
  }

  function startResendTimer() {
    clearInterval(countdownInterval);
    let remaining = 30;
    resendOtpBtn.disabled = true;
    otpTimerText.hidden = false;
    otpCountdownEl.textContent = `${remaining}s`;

    countdownInterval = setInterval(() => {
      remaining -= 1;
      if (remaining <= 0) {
        clearInterval(countdownInterval);
        otpTimerText.hidden = true;
        resendOtpBtn.disabled = false;
      } else {
        otpCountdownEl.textContent = `${remaining}s`;
      }
    }, 1000);
  }

  function clearOtpInputs() {
    otpBoxes.forEach((box) => {
      box.value = "";
      box.classList.remove("input-invalid");
    });
    errOtpEl.textContent = "";
  }

  function dispatchWhatsAppOtp() {
    activeOtp = generateOtp();
    maskedPhoneEl.textContent = maskPhone(pendingBooking.countryCode, pendingBooking.phoneDigits);
    demoOtpInlineEl.textContent = activeOtp;
    clearOtpInputs();
    showPanel(stepOtp);
    startResendTimer();
    showWhatsAppToast(activeOtp);
    otpBoxes[0].focus();
  }

  function updateAuthUI(session) {
    if (!session) {
      navLoginBtn.hidden = false;
      navUserPill.hidden = true;
      return;
    }

    const firstName = session.fullName.split(" ")[0] || "Patient";
    navUserAvatar.textContent = firstName.charAt(0).toUpperCase();
    navUserName.textContent = firstName;
    navLoginBtn.hidden = true;
    navUserPill.hidden = false;

    confGreetingName.textContent = firstName;
    confBookingId.textContent = session.bookingId;
    confPatient.textContent = `${session.fullName} (${session.age} yrs, ${session.gender})`;
    confDepartment.textContent = session.department;
    confDatetime.textContent = `${formatDisplayDate(session.appointmentDate)} · ${session.timeSlot}`;
    confPhone.textContent = session.fullPhone;
    confEmail.textContent = session.email;
  }

  function saveSession(session) {
    try {
      localStorage.setItem(SESSION_KEY, JSON.stringify(session));
    } catch {
      // Ignore storage quota errors in private browsing modes
    }
  }

  function loadSession() {
    try {
      const raw = localStorage.getItem(SESSION_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function clearSession() {
    try {
      localStorage.removeItem(SESSION_KEY);
    } catch {
      // Ignore storage errors
    }
  }

  function handleLogout() {
    clearSession();
    pendingBooking = null;
    activeOtp = "";
    clearInterval(countdownInterval);
    waToast.hidden = true;
    updateAuthUI(null);
    appointmentForm.reset();
    dateInput.value = getTodayISO();
    document.getElementById("waConsent").checked = true;
    clearAllErrors();
    showPanel(stepForm);
  }

  // Event Listeners
  phoneInput.addEventListener("input", () => {
    phoneInput.value = phoneInput.value.replace(/\D/g, "");
  });

  appointmentForm.addEventListener("submit", (event) => {
    event.preventDefault();
    const data = validateBookingForm();
    if (!data) return;

    pendingBooking = data;
    const labelEl = getOtpBtn.querySelector(".btn-label");
    getOtpBtn.disabled = true;
    labelEl.textContent = "Sending OTP to WhatsApp...";

    // Brief simulated API delay before switching to OTP verification
    setTimeout(() => {
      getOtpBtn.disabled = false;
      labelEl.textContent = "Get OTP on WhatsApp";
      dispatchWhatsAppOtp();
    }, 650);
  });

  backToFormBtn.addEventListener("click", () => {
    clearInterval(countdownInterval);
    showPanel(stepForm);
  });

  waToastClose.addEventListener("click", () => {
    waToast.hidden = true;
  });

  autofillOtpBtn.addEventListener("click", () => {
    if (!activeOtp) return;
    activeOtp.split("").forEach((digit, idx) => {
      if (otpBoxes[idx]) otpBoxes[idx].value = digit;
    });
    errOtpEl.textContent = "";
    otpBoxes.forEach((box) => box.classList.remove("input-invalid"));
    otpBoxes[otpBoxes.length - 1].focus();
  });

  resendOtpBtn.addEventListener("click", () => {
    if (!pendingBooking || resendOtpBtn.disabled) return;
    dispatchWhatsAppOtp();
  });

  // 6-digit OTP box behavior (typing, backspace, arrow navigation, paste)
  otpBoxes.forEach((box, idx) => {
    box.addEventListener("input", (event) => {
      const digits = event.target.value.replace(/\D/g, "");
      errOtpEl.textContent = "";
      otpBoxes.forEach((b) => b.classList.remove("input-invalid"));

      if (!digits) {
        box.value = "";
        return;
      }

      if (digits.length > 1) {
        digits
          .slice(0, otpBoxes.length - idx)
          .split("")
          .forEach((char, offset) => {
            otpBoxes[idx + offset].value = char;
          });
        const nextIdx = Math.min(idx + digits.length, otpBoxes.length - 1);
        otpBoxes[nextIdx].focus();
        return;
      }

      box.value = digits;
      if (idx < otpBoxes.length - 1) {
        otpBoxes[idx + 1].focus();
      }
    });

    box.addEventListener("keydown", (event) => {
      if (event.key === "Backspace" && !box.value && idx > 0) {
        otpBoxes[idx - 1].value = "";
        otpBoxes[idx - 1].focus();
      } else if (event.key === "ArrowLeft" && idx > 0) {
        otpBoxes[idx - 1].focus();
      } else if (event.key === "ArrowRight" && idx < otpBoxes.length - 1) {
        otpBoxes[idx + 1].focus();
      }
    });

    box.addEventListener("paste", (event) => {
      event.preventDefault();
      const pasted = (event.clipboardData || window.clipboardData)
        .getData("text")
        .replace(/\D/g, "")
        .slice(0, otpBoxes.length);
      if (!pasted) return;
      pasted.split("").forEach((char, offset) => {
        if (otpBoxes[offset]) otpBoxes[offset].value = char;
      });
      const focusIdx = Math.min(pasted.length, otpBoxes.length - 1);
      otpBoxes[focusIdx].focus();
    });
  });

  otpForm.addEventListener("submit", (event) => {
    event.preventDefault();
    const enteredOtp = otpBoxes.map((b) => b.value).join("");

    if (enteredOtp.length < 6) {
      errOtpEl.textContent = "Please enter all 6 digits sent to your WhatsApp.";
      otpBoxes.forEach((b) => {
        if (!b.value) b.classList.add("input-invalid");
      });
      return;
    }

    if (enteredOtp !== activeOtp) {
      errOtpEl.textContent = "Incorrect OTP. Please check your WhatsApp message and try again.";
      otpBoxes.forEach((b) => b.classList.add("input-invalid"));
      return;
    }

    clearInterval(countdownInterval);
    waToast.hidden = true;

    const session = {
      ...pendingBooking,
      bookingId: generateBookingId(),
      verifiedAt: new Date().toISOString(),
    };

    saveSession(session);
    updateAuthUI(session);
    showPanel(stepSuccess);
  });

  bookAnotherBtn.addEventListener("click", () => {
    const existing = loadSession();
    if (existing) {
      document.getElementById("fullName").value = existing.fullName;
      document.getElementById("email").value = existing.email;
      document.getElementById("countryCode").value = existing.countryCode;
      phoneInput.value = existing.phoneDigits;
      document.getElementById("age").value = existing.age;
      document.getElementById("gender").value = existing.gender;
    }
    dateInput.value = getTodayISO();
    document.getElementById("timeSlot").value = "";
    document.getElementById("symptoms").value = "";
    clearAllErrors();
    showPanel(stepForm);
  });

  logoutBtn.addEventListener("click", handleLogout);
  logoutCardBtn.addEventListener("click", handleLogout);

  // Initialize defaults & restore logged-in session if present
  function init() {
    const today = getTodayISO();
    dateInput.min = today;
    dateInput.value = today;

    const yearEl = document.getElementById("current-year");
    if (yearEl) yearEl.textContent = String(new Date().getFullYear());

    const existingSession = loadSession();
    if (existingSession) {
      updateAuthUI(existingSession);
      showPanel(stepSuccess);
    } else {
      updateAuthUI(null);
      showPanel(stepForm);
    }
  }

  init();
})();
