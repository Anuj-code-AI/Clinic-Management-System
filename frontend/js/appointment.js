/**
 * Keshar Ayurved — Appointment Request Form Controller (Frontend Prototype)
 * Pure Vanilla JavaScript (ES Module)
 *
 * IMPORTANT:
 * - Frontend-only mock submission. No backend APIs are called.
 * - No real WhatsApp OTP, SMS, or email is sent.
 * - No fake appointment ID or "confirmed booking" message is generated.
 */

import { qs } from './utils.js';
import {
  MAX_SYMPTOMS_LENGTH,
  getLocalTodayISO,
  validateFullName,
  validateEmail,
  validatePhone,
  validateAge,
  validateGender,
  validateConsultationType,
  validateDate,
  validateTimeSlot,
  validateSymptoms,
  applyFieldState,
} from './validation.js';
import { initOtp } from './otp.js';

const SUBMIT_DELAY_MS = 850;

export function initAppointmentForm() {
  const form = qs('#appointment-form');
  if (!form) return;

  const fullNameEl = qs('#apt-name');
  const emailEl = qs('#apt-email');
  const countryEl = qs('#apt-country-code');
  const phoneEl = qs('#apt-phone');
  const ageEl = qs('#apt-age');
  const genderEl = qs('#apt-gender');
  const typeEl = qs('#apt-type');
  const dateEl = qs('#apt-date');
  const slotEl = qs('#apt-slot');
  const symptomsEl = qs('#apt-symptoms');
  const symptomsCountEl = qs('#apt-symptoms-count');
  const submitBtn = qs('#btn-submit-appointment');
  const submitNoteEl = qs('#apt-submit-note');
  const errorBanner = qs('#apt-submit-error');
  const successPanel = qs('#apt-success-panel');
  const resetBtn = qs('#btn-new-request');
  const simErrorToggle = qs('#apt-simulate-error');

  // Set min date to today in local timezone
  if (dateEl) {
    dateEl.setAttribute('min', getLocalTodayISO());
  }

  let isSubmitting = false;

  const fields = [
    {
      el: fullNameEl,
      err: qs('#apt-name-error'),
      validate: () => validateFullName(fullNameEl?.value),
      trimOnBlur: true,
    },
    {
      el: emailEl,
      err: qs('#apt-email-error'),
      validate: () => validateEmail(emailEl?.value),
      trimOnBlur: true,
    },
    {
      el: phoneEl,
      err: qs('#apt-phone-error'),
      validate: () => validatePhone(countryEl?.value || '+91', phoneEl?.value),
      trimOnBlur: false,
    },
    {
      el: ageEl,
      err: qs('#apt-age-error'),
      validate: () => validateAge(ageEl?.value),
      trimOnBlur: false,
    },
    {
      el: genderEl,
      err: qs('#apt-gender-error'),
      validate: () => validateGender(genderEl?.value),
      trimOnBlur: false,
    },
    {
      el: typeEl,
      err: qs('#apt-type-error'),
      validate: () => validateConsultationType(typeEl?.value),
      trimOnBlur: false,
    },
    {
      el: dateEl,
      err: qs('#apt-date-error'),
      validate: () => validateDate(dateEl?.value),
      trimOnBlur: false,
    },
    {
      el: slotEl,
      err: qs('#apt-slot-error'),
      validate: () => validateTimeSlot(slotEl?.value),
      trimOnBlur: false,
    },
    {
      el: symptomsEl,
      err: qs('#apt-symptoms-error'),
      validate: () => validateSymptoms(symptomsEl?.value),
      trimOnBlur: false,
      optional: true,
    },
  ];

  const updateSubmitHint = (otpVerified) => {
    if (!submitNoteEl) return;
    if (otpVerified) {
      submitNoteEl.textContent =
        'Mock verification complete. Submitting runs a frontend-only simulation — no backend request is sent.';
    } else {
      submitNoteEl.textContent =
        'Complete all required fields and verify your WhatsApp number (mock mode) to submit.';
    }
  };

  const otp = initOtp({
    onStateChange: (_state, isVerified) => {
      updateSubmitHint(isVerified);
    },
  });

  // Character counter for optional symptoms textarea
  const updateSymptomsCounter = () => {
    if (!symptomsEl || !symptomsCountEl) return;
    const len = symptomsEl.value.length;
    symptomsCountEl.textContent = `${len} / ${MAX_SYMPTOMS_LENGTH}`;
  };
  updateSymptomsCounter();
  if (symptomsEl) {
    symptomsEl.addEventListener('input', updateSymptomsCounter);
  }

  // Blur validation + clear error on input/change
  fields.forEach((field) => {
    if (!field.el) return;

    field.el.addEventListener('blur', () => {
      if (field.trimOnBlur) {
        field.el.value = field.el.value.trim();
      }
      if (field.optional && !field.el.value.trim()) {
        applyFieldState(field.el, field.err, '', { markValid: false });
        return;
      }
      const message = field.validate();
      applyFieldState(field.el, field.err, message, { markValid: true });
    });

    const eventName = field.el.tagName === 'SELECT' || field.el.type === 'date' ? 'change' : 'input';
    field.el.addEventListener(eventName, () => {
      if (errorBanner) errorBanner.hidden = true;
      const message = field.validate();
      if (!message) {
        applyFieldState(field.el, field.err, '', { markValid: !field.optional });
      }
    });
  });

  // Submit handler (strict JS validation + OTP check + mock submission)
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    if (errorBanner) errorBanner.hidden = true;

    let firstInvalidEl = null;
    fields.forEach((field) => {
      if (!field.el) return;
      if (field.trimOnBlur) {
        field.el.value = field.el.value.trim();
      }
      const message = field.validate();
      applyFieldState(field.el, field.err, message, { markValid: !field.optional });
      if (message && !firstInvalidEl) {
        firstInvalidEl = field.el;
      }
    });

    if (firstInvalidEl) {
      firstInvalidEl.focus({ preventScroll: false });
      return;
    }

    if (!otp.isVerified()) {
      otp.requireVerificationError();
      const target = qs('#otp-panel:not([hidden]) #apt-otp-input') || phoneEl;
      if (target) target.focus({ preventScroll: false });
      return;
    }

    isSubmitting = true;
    if (submitBtn) {
      submitBtn.disabled = true;
      submitBtn.textContent = 'Submitting...';
    }

    await new Promise((resolve) => window.setTimeout(resolve, SUBMIT_DELAY_MS));

    const shouldSimulateError = Boolean(simErrorToggle && simErrorToggle.checked);
    isSubmitting = false;

    if (submitBtn) {
      submitBtn.disabled = false;
      submitBtn.textContent = 'Submit Appointment Request';
    }

    if (shouldSimulateError) {
      if (errorBanner) {
        errorBanner.hidden = false;
        errorBanner.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      }
      return;
    }

    // Success state (frontend-only simulation — no appointment ID, not a confirmed booking)
    form.hidden = true;
    if (successPanel) {
      successPanel.hidden = false;
      if (window.gsap && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        window.gsap.fromTo(
          successPanel,
          { opacity: 0, y: 12 },
          { opacity: 1, y: 0, duration: 0.4, ease: 'power2.out', clearProps: 'transform,opacity' }
        );
      }
      const heading = qs('#apt-success-heading', successPanel);
      if (heading) heading.focus({ preventScroll: true });
    }
  });

  if (resetBtn) {
    resetBtn.addEventListener('click', () => {
      form.reset();
      if (countryEl) countryEl.value = '+91';
      if (dateEl) dateEl.setAttribute('min', getLocalTodayISO());
      fields.forEach((f) => applyFieldState(f.el, f.err, '', { markValid: false }));
      updateSymptomsCounter();
      if (errorBanner) errorBanner.hidden = true;
      otp.reset();
      if (successPanel) successPanel.hidden = true;
      form.hidden = false;
      if (fullNameEl) fullNameEl.focus({ preventScroll: true });
    });
  }
}
