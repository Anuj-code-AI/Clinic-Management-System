(() => {
  const api = window.ClinicApi;
  const clinicTime = window.ClinicTime;

  const stepForm = document.getElementById("step-form");
  const stepOtp = document.getElementById("step-otp");
  const stepSuccess = document.getElementById("step-success");

  const bookingFormError = document.getElementById("booking-form-error");
  const appointmentForm = document.getElementById("appointment-form");
  const getOtpBtn = document.getElementById("get-otp-btn");

  const fullNameInput = document.getElementById("fullName");
  const countryCodeSelect = document.getElementById("countryCode");
  const phoneInput = document.getElementById("phone");
  const emailInput = document.getElementById("email");
  const dobInput = document.getElementById("dateOfBirth");
  const genderSelect = document.getElementById("gender");
  const addressInput = document.getElementById("address");
  const dateInput = document.getElementById("appointmentDate");
  const timeSlotSelect = document.getElementById("timeSlot");
  const slotMetaText = document.getElementById("slot-meta-text");

  const backToFormBtn = document.getElementById("back-to-form-btn");
  const maskedPhoneEl = document.getElementById("masked-phone");
  const otpExpiryText = document.getElementById("otp-expiry-text");
  const otpFormError = document.getElementById("otp-form-error");
  const otpForm = document.getElementById("otp-form");
  const otpBoxes = Array.from(document.querySelectorAll(".otp-box"));
  const errOtpEl = document.getElementById("err-otp");
  const verifyOtpBtn = document.getElementById("verify-otp-btn");
  const otpTimerText = document.getElementById("otp-timer-text");
  const otpCountdownEl = document.getElementById("otp-countdown");
  const resendOtpBtn = document.getElementById("resend-otp-btn");

  const confStatusTag = document.getElementById("conf-status-tag");
  const confBookingRef = document.getElementById("conf-booking-ref");
  const confPatient = document.getElementById("conf-patient");
  const confDatetime = document.getElementById("conf-datetime");
  const confApptStatus = document.getElementById("conf-appt-status");
  const confQueueRow = document.getElementById("conf-queue-row");
  const confQueue = document.getElementById("conf-queue");
  const confQueueNote = document.getElementById("conf-queue-note");
  const confPhone = document.getElementById("conf-phone");
  const bookAnotherBtn = document.getElementById("book-another-btn");

  let pendingBooking = null;
  let activeChallengeId = null;
  let verifiedChallengeId = null;
  let verifiedPhone = null;
  let countdownInterval = null;
  let availabilityRequestId = 0;

  function showPanel(panel) {
    stepForm.hidden = panel !== stepForm;
    stepOtp.hidden = panel !== stepOtp;
    stepSuccess.hidden = panel !== stepSuccess;
  }

  function showBanner(el, message) {
    if (!message) {
      el.hidden = true;
      el.textContent = "";
      return;
    }
    el.textContent = message;
    el.hidden = false;
  }

  function setFieldError(id, message) {
    const errEl = document.getElementById(`err-${id}`);
    const inputEl = document.getElementById(id);
    if (errEl) errEl.textContent = message || "";
    if (inputEl) inputEl.classList.toggle("input-invalid", Boolean(message));
  }

  function clearAllErrors() {
    ["fullName", "phone", "email", "dateOfBirth", "gender", "appointmentDate", "timeSlot", "address"].forEach(
      (id) => setFieldError(id, "")
    );
    showBanner(bookingFormError, "");
    showBanner(otpFormError, "");
    errOtpEl.textContent = "";
  }

  function applyServerErrors(err, bannerEl) {
    if (err && err.errors && typeof err.errors === "object") {
      let hasFieldErr = false;
      Object.entries(err.errors).forEach(([field, msg]) => {
        const mappedField = field === "startTime" ? "timeSlot" : field;
        if (document.getElementById(`err-${mappedField}`)) {
          setFieldError(mappedField, msg);
          hasFieldErr = true;
        }
      });
      if (hasFieldErr) {
        showBanner(bannerEl, err.message || "Please check the highlighted fields.");
        return;
      }
    }
    showBanner(bannerEl, err?.message || "Something went wrong. Please try again.");
  }

  function maskPhone(e164) {
    if (!e164 || e164.length < 6) return e164 || "";
    const tail = e164.slice(-4);
    const prefix = e164.slice(0, 3);
    return `${prefix} ******${tail}`;
  }

  async function loadAvailability(dateValue) {
    const reqId = ++availabilityRequestId;
    setFieldError("timeSlot", "");
    slotMetaText.textContent = "";
    timeSlotSelect.disabled = true;
    timeSlotSelect.innerHTML = '<option value="">Loading available slots...</option>';

    if (!dateValue) {
      timeSlotSelect.innerHTML = '<option value="">Select a date first</option>';
      return;
    }

    const today = clinicTime.getTodayDate();
    if (!clinicTime.isValidLocalDate(dateValue) || dateValue < today) {
      timeSlotSelect.innerHTML = '<option value="">Past dates unavailable</option>';
      setFieldError("appointmentDate", "Please select today or an upcoming date.");
      return;
    }
    setFieldError("appointmentDate", "");

    try {
      const data = await api.get(`/api/v1/booking/availability?date=${encodeURIComponent(dateValue)}`, {
        auth: false,
      });
      if (reqId !== availabilityRequestId) return;

      const slots = Array.isArray(data?.slots) ? data.slots : [];
      if (data?.timezone) {
        clinicTime.setTimeZone(data.timezone);
      }
      const tz = data?.timezone || clinicTime.getTimeZone();
      const duration = data?.slotDurationMinutes;

      if (slots.length === 0) {
        timeSlotSelect.innerHTML = '<option value="">No slots available for this date</option>';
        timeSlotSelect.disabled = true;
        slotMetaText.textContent = `No consultation slots are open on ${clinicTime.formatLocalDate(dateValue)} (${tz}). Please choose another date.`;
        return;
      }

      timeSlotSelect.innerHTML = '<option value="">Select a time slot</option>';
      slots.forEach((slot) => {
        const opt = document.createElement("option");
        opt.value = clinicTime.normalizeLocalTime(slot.startTime);
        opt.textContent = `${clinicTime.formatLocalTime(slot.startTime)} – ${clinicTime.formatLocalTime(slot.endTime)}`;
        timeSlotSelect.appendChild(opt);
      });
      timeSlotSelect.disabled = false;
      slotMetaText.textContent = duration
        ? `${slots.length} slot(s) available · ${duration} min each · ${tz}`
        : `${slots.length} slot(s) available · ${tz}`;
    } catch (err) {
      if (reqId !== availabilityRequestId) return;
      timeSlotSelect.innerHTML = '<option value="">Unable to load slots</option>';
      timeSlotSelect.disabled = true;
      slotMetaText.textContent = "";
      showBanner(bookingFormError, err?.message || "Could not load available slots for this date.");
    }
  }

  function validateBookingForm() {
    clearAllErrors();
    let valid = true;

    const fullName = fullNameInput.value.trim();
    const countryCode = countryCodeSelect.value;
    const phoneDigits = phoneInput.value.replace(/\D/g, "");
    const e164Phone = `${countryCode}${phoneDigits}`;
    const email = emailInput.value.trim();
    const dateOfBirth = dobInput.value;
    const gender = genderSelect.value;
    const address = addressInput.value.trim();
    const appointmentDate = dateInput.value;
    const startTime = timeSlotSelect.value;

    if (!fullName || fullName.length > 150) {
      setFieldError("fullName", "Enter the patient's full name (max 150 characters).");
      valid = false;
    }

    if (!/^\+[1-9]\d{7,14}$/.test(e164Phone)) {
      setFieldError("phone", "Enter a valid phone number in international E.164 format.");
      valid = false;
    }

    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email)) {
      setFieldError("email", "Enter a valid email address.");
      valid = false;
    }

    const today = clinicTime.getTodayDate();
    if (dateOfBirth && (!clinicTime.isValidLocalDate(dateOfBirth) || dateOfBirth >= today)) {
      setFieldError("dateOfBirth", "Date of birth must be in the past.");
      valid = false;
    }

    if (!appointmentDate || !clinicTime.isValidLocalDate(appointmentDate) || appointmentDate < today) {
      setFieldError("appointmentDate", "Select today or an upcoming date.");
      valid = false;
    }

    if (!startTime) {
      setFieldError("timeSlot", "Select an available consultation slot.");
      valid = false;
    }

    if (!valid) return null;

    return {
      fullName,
      phone: e164Phone,
      email: email || null,
      dateOfBirth: dateOfBirth || null,
      gender: gender || null,
      address: address || null,
      appointmentDate,
      startTime,
    };
  }

  function startResendTimer(seconds) {
    clearInterval(countdownInterval);
    let remaining = Math.max(Number(seconds) || 30, 1);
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
    showBanner(otpFormError, "");
  }

  async function sendOtpChallenge(phone) {
    const data = await api.post("/api/v1/booking/otp/send", { phone }, { auth: false });
    activeChallengeId = data.challengeId;
    verifiedChallengeId = null;
    verifiedPhone = null;

    maskedPhoneEl.textContent = maskPhone(phone);
    otpExpiryText.textContent = data.expiresAt
      ? `Code expires at ${clinicTime.formatTimestamp(data.expiresAt)}`
      : "";

    clearOtpInputs();
    showPanel(stepOtp);
    startResendTimer(data.resendAfterSeconds);
    otpBoxes[0].focus();
  }

  function renderBookingSuccess(booking, patientData) {
    confStatusTag.textContent = booking.appointmentStatus || "Confirmed";
    confBookingRef.textContent = booking.bookingReference || "—";
    confPatient.textContent = patientData.fullName;

    const dateText = clinicTime.formatLocalDate(booking.appointmentDate);
    const timeText = booking.endTime
      ? `${clinicTime.formatLocalTime(booking.startTime)} – ${clinicTime.formatLocalTime(booking.endTime)}`
      : clinicTime.formatLocalTime(booking.startTime);
    confDatetime.textContent = `${dateText} · ${timeText} (${booking.timezone || clinicTime.getTimeZone()})`;

    confApptStatus.textContent = booking.appointmentStatus || "—";
    if (booking.queueNumber !== null && booking.queueNumber !== undefined) {
      confQueueRow.hidden = false;
      if (confQueueNote) confQueueNote.hidden = true;
      confQueue.textContent = `#${booking.queueNumber}${booking.queueStatus ? ` (${booking.queueStatus})` : ""}`;
    } else {
      confQueueRow.hidden = true;
      if (confQueueNote) confQueueNote.hidden = false;
    }
    confPhone.textContent = patientData.phone;
    showPanel(stepSuccess);
  }

  phoneInput.addEventListener("input", () => {
    phoneInput.value = phoneInput.value.replace(/\D/g, "");
  });

  dateInput.addEventListener("change", () => {
    loadAvailability(dateInput.value);
  });

  appointmentForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formData = validateBookingForm();
    if (!formData) return;

    pendingBooking = formData;
    const labelEl = getOtpBtn.querySelector(".btn-label");
    getOtpBtn.disabled = true;
    labelEl.textContent = "Sending OTP...";

    try {
      if (verifiedChallengeId && verifiedPhone === formData.phone) {
        // Phone already verified in this flow (e.g., user came back to pick another slot after 409)
        const booking = await api.post(
          "/api/v1/booking",
          { ...formData, otpChallengeId: verifiedChallengeId },
          { auth: false }
        );
        renderBookingSuccess(booking, formData);
        return;
      }

      await sendOtpChallenge(formData.phone);
    } catch (err) {
      if (err?.status === 409) {
        showBanner(
          bookingFormError,
          err.message || "Selected slot is no longer available. Please choose another slot."
        );
        await loadAvailability(formData.appointmentDate);
      } else {
        applyServerErrors(err, bookingFormError);
      }
    } finally {
      getOtpBtn.disabled = false;
      labelEl.textContent = "Send Verification OTP";
    }
  });

  backToFormBtn.addEventListener("click", () => {
    clearInterval(countdownInterval);
    showPanel(stepForm);
  });

  resendOtpBtn.addEventListener("click", async () => {
    if (!pendingBooking || resendOtpBtn.disabled) return;
    resendOtpBtn.disabled = true;
    showBanner(otpFormError, "");
    try {
      await sendOtpChallenge(pendingBooking.phone);
    } catch (err) {
      applyServerErrors(err, otpFormError);
      resendOtpBtn.disabled = false;
    }
  });

  // 8-digit OTP box behavior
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

  otpForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!pendingBooking || !activeChallengeId) {
      showBanner(otpFormError, "OTP session missing. Please go back and request a new OTP.");
      return;
    }

    const enteredOtp = otpBoxes.map((b) => b.value).join("");
    if (!/^\d{8}$/.test(enteredOtp)) {
      errOtpEl.textContent = "Please enter the complete 8-digit OTP.";
      otpBoxes.forEach((b) => b.classList.add("input-invalid"));
      return;
    }

    verifyOtpBtn.disabled = true;
    verifyOtpBtn.textContent = "Verifying & Booking...";
    errOtpEl.textContent = "";
    showBanner(otpFormError, "");

    try {
      if (verifiedChallengeId !== activeChallengeId) {
        await api.post(
          "/api/v1/booking/otp/verify",
          {
            challengeId: activeChallengeId,
            phone: pendingBooking.phone,
            otp: enteredOtp,
          },
          { auth: false }
        );
        verifiedChallengeId = activeChallengeId;
        verifiedPhone = pendingBooking.phone;
      }

      const booking = await api.post(
        "/api/v1/booking",
        {
          ...pendingBooking,
          otpChallengeId: activeChallengeId,
        },
        { auth: false }
      );

      clearInterval(countdownInterval);
      renderBookingSuccess(booking, pendingBooking);
    } catch (err) {
      if (err?.status === 409) {
        clearInterval(countdownInterval);
        showPanel(stepForm);
        showBanner(
          bookingFormError,
          err.message || "That slot was just taken. Please pick another available slot."
        );
        await loadAvailability(pendingBooking.appointmentDate);
      } else {
        applyServerErrors(err, otpFormError);
      }
    } finally {
      verifyOtpBtn.disabled = false;
      verifyOtpBtn.textContent = "Verify OTP & Confirm Booking";
    }
  });

  bookAnotherBtn.addEventListener("click", () => {
    pendingBooking = null;
    activeChallengeId = null;
    verifiedChallengeId = null;
    verifiedPhone = null;
    appointmentForm.reset();
    clearAllErrors();
    const today = clinicTime.getTodayDate();
    dateInput.min = today;
    dateInput.value = today;
    showPanel(stepForm);
    loadAvailability(today);
  });

  // Init
  const today = clinicTime.getTodayDate();
  dateInput.min = today;
  dateInput.value = today;
  dobInput.max = today;
  const yearEl = document.getElementById("current-year");
  if (yearEl) {
    yearEl.textContent = today.slice(0, 4);
  }
  loadAvailability(today);
})();
