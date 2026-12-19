/**
 * Keshar Ayurved — Appointment Form Validation Utilities
 * Pure Vanilla JavaScript (ES Module)
 *
 * All validation is executed client-side in JavaScript (never relies solely on HTML attributes).
 */

export const PHONE_RULES = {
  '+91': { label: 'India (+91)', min: 10, max: 10, pattern: /^[6-9]\d{9}$/, hint: '10-digit Indian mobile number starting with 6–9' },
  '+1': { label: 'US/Canada (+1)', min: 10, max: 10, pattern: /^\d{10}$/, hint: '10-digit phone number' },
  '+44': { label: 'UK (+44)', min: 10, max: 11, pattern: /^\d{10,11}$/, hint: '10 or 11-digit UK phone number' },
  '+971': { label: 'UAE (+971)', min: 9, max: 9, pattern: /^\d{9}$/, hint: '9-digit UAE mobile number' },
  '+61': { label: 'Australia (+61)', min: 9, max: 9, pattern: /^\d{9}$/, hint: '9-digit Australian mobile number' },
  '+65': { label: 'Singapore (+65)', min: 8, max: 8, pattern: /^\d{8}$/, hint: '8-digit Singapore phone number' },
};

export const MAX_SYMPTOMS_LENGTH = 500;

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

/**
 * Get today's date in local timezone as YYYY-MM-DD (avoids UTC off-by-one issues).
 * @returns {string}
 */
export function getLocalTodayISO() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

/**
 * Extract digits only from a phone input string.
 * @param {string} value
 * @returns {string}
 */
export function cleanPhoneDigits(value) {
  return String(value || '').replace(/\D+/g, '');
}

/**
 * Partially mask a verified/destination phone number (e.g. +91 ••••••3210).
 * @param {string} countryCode
 * @param {string} rawPhone
 * @returns {string}
 */
export function maskPhoneNumber(countryCode, rawPhone) {
  const digits = cleanPhoneDigits(rawPhone);
  if (digits.length <= 4) return `${countryCode} ${digits}`;
  const visible = digits.slice(-4);
  const masked = '•'.repeat(Math.max(4, digits.length - 4));
  return `${countryCode} ${masked}${visible}`;
}

export function validateFullName(value) {
  const trimmed = String(value || '').trim();
  if (!trimmed) return 'Please enter the patient’s full name.';
  if (trimmed.length < 2) return 'Please enter at least 2 characters for the full name.';
  if (trimmed.length > 100) return 'Full name must be 100 characters or fewer.';
  return '';
}

export function validateEmail(value) {
  const trimmed = String(value || '').trim();
  if (!trimmed) return 'Please enter your email address.';
  if (!EMAIL_PATTERN.test(trimmed)) return 'Please enter a valid email address (e.g., name@example.com).';
  return '';
}

export function validatePhone(countryCode, rawValue) {
  const digits = cleanPhoneDigits(rawValue);
  const rule = PHONE_RULES[countryCode] || { min: 7, max: 15, pattern: /^\d{7,15}$/, hint: '7–15 digit phone number' };

  if (!digits) return 'Please enter your WhatsApp phone number.';
  if (!rule.pattern.test(digits)) {
    return `Please enter a valid ${rule.hint}.`;
  }
  return '';
}

export function validateAge(value) {
  const trimmed = String(value ?? '').trim();
  if (!trimmed) return 'Please enter the patient’s age.';
  if (!/^\d+$/.test(trimmed)) return 'Please enter a valid whole number for age.';
  const num = Number.parseInt(trimmed, 10);
  if (num < 1 || num > 120) return 'Please enter a valid age between 1 and 120.';
  return '';
}

export function validateGender(value) {
  const allowed = ['Male', 'Female', 'Other', 'Prefer not to say'];
  if (!value || !allowed.includes(value)) return 'Please select a gender option.';
  return '';
}

export function validateConsultationType(value) {
  const allowed = [
    'General Ayurvedic Consultation',
    'Panchakarma Consultation',
    'Follow-up Consultation',
  ];
  if (!value || !allowed.includes(value)) return 'Please select a consultation type.';
  return '';
}

export function validateDate(value) {
  const trimmed = String(value || '').trim();
  if (!trimmed) return 'Please select a preferred appointment date.';
  if (!/^\d{4}-\d{2}-\d{2}$/.test(trimmed)) return 'Please choose a valid date.';
  if (trimmed < getLocalTodayISO()) return 'Please select today or a future date.';
  return '';
}

export function validateTimeSlot(value) {
  if (!String(value || '').trim()) return 'Please select a preferred time slot.';
  return '';
}

export function validateSymptoms(value) {
  const str = String(value || '');
  if (str.length > MAX_SYMPTOMS_LENGTH) {
    return `Please keep your description within ${MAX_SYMPTOMS_LENGTH} characters.`;
  }
  return '';
}

/**
 * Update accessible visual validation state for a form control.
 * @param {HTMLElement | null} inputEl
 * @param {HTMLElement | null} errorEl
 * @param {string} message - empty string means valid
 * @param {{ markValid?: boolean }} [options]
 */
export function applyFieldState(inputEl, errorEl, message, options = {}) {
  if (!inputEl) return;

  if (message) {
    inputEl.setAttribute('aria-invalid', 'true');
    inputEl.classList.add('form-input-error');
    inputEl.classList.remove('form-input-valid');
    if (errorEl) {
      errorEl.textContent = message;
      errorEl.hidden = false;
    }
  } else {
    inputEl.setAttribute('aria-invalid', 'false');
    inputEl.classList.remove('form-input-error');
    if (options.markValid && String(inputEl.value || '').trim().length > 0) {
      inputEl.classList.add('form-input-valid');
    } else {
      inputEl.classList.remove('form-input-valid');
    }
    if (errorEl) {
      errorEl.textContent = '';
      errorEl.hidden = true;
    }
  }
}
