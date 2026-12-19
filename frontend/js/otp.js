/**
 * Keshar Ayurved — WhatsApp OTP Verification UI Controller (Mock Mode Only)
 * Pure Vanilla JavaScript (ES Module)
 *
 * SECURITY & PROTOTYPE NOTICE:
 * - No real WhatsApp message is sent.
 * - No hardcoded production OTP (e.g. "123456") is used.
 * - No backend endpoints or third-party OTP APIs are called.
 * - Generates an ephemeral 6-digit test code locally via crypto.getRandomValues
 *   solely to demonstrate and test all UI states.
 * - Replace `mockOtpAdapter` with a backend API adapter during real integration.
 */

import { qs } from './utils.js';
import { cleanPhoneDigits, maskPhoneNumber, validatePhone } from './validation.js';

const RESEND_SECONDS = 30;
const SEND_DELAY_MS = 700;
const VERIFY_DELAY_MS = 450;

/**
 * Generate a random 6-digit mock verification code for local UI state testing.
 * @returns {string}
 */
function generateMockCode() {
  if (typeof window !== 'undefined' && window.crypto && window.crypto.getRandomValues) {
    const arr = new Uint32Array(1);
    window.crypto.getRandomValues(arr);
    return String(100000 + (arr[0] % 900000));
  }
  return String(Math.floor(100000 + Math.random() * 900000));
}

/**
 * Replaceable OTP adapter interface.
 * Swap this object in a future integration phase to call real backend endpoints.
 */
const mockOtpAdapter = {
  async send({ countryCode, phone }) {
    await new Promise((resolve) => window.setTimeout(resolve, SEND_DELAY_MS));
    return {
      ok: true,
      maskedPhone: maskPhoneNumber(countryCode, phone),
      // Development-only ephemeral code returned solely so the UI prototype can show it
      mockTestCode: generateMockCode(),
      expiresInSeconds: 180,
    };
  },
  async verify({ enteredCode, expectedCode, isExpired }) {
    await new Promise((resolve) => window.setTimeout(resolve, VERIFY_DELAY_MS));
    if (isExpired) return { ok: false, reason: 'expired' };
    if (!expectedCode || enteredCode !== expectedCode) return { ok: false, reason: 'invalid' };
    return { ok: true };
  },
};

/**
 * Initialize the WhatsApp OTP UI flow.
 * @param {{ onStateChange?: (state: string, isVerified: boolean) => void }} [options]
 */
export function initOtp(options = {}) {
  const countryEl = qs('#apt-country-code');
  const phoneEl = qs('#apt-phone');
  const phoneErrorEl = qs('#apt-phone-error');
  const getOtpBtn = qs('#btn-get-otp');

  const panel = qs('#otp-panel');
  const maskedPhoneEl = qs('#otp-masked-phone');
  const mockBannerEl = qs('#otp-mock-code');
  const otpInput = qs('#apt-otp-input');
  const verifyBtn = qs('#btn-verify-otp');
  const resendBtn = qs('#btn-resend-otp');
  const resendTimerEl = qs('#otp-resend-timer');
  const changeNumberBtn = qs('#btn-change-number');
  const simulateExpireBtn = qs('#btn-simulate-expire');

  const statusBox = qs('#otp-status-box');
  const verifiedBox = qs('#otp-verified-box');
  const verifiedTextEl = qs('#otp-verified-text');
  const verifiedChangeBtn = qs('#btn-verified-change-number');
  const requirementNoteEl = qs('#otp-requirement-note');

  if (!countryEl || !phoneEl || !getOtpBtn || !panel) {
    return {
      isVerified: () => false,
      getVerifiedPhone: () => '',
      requireVerificationError: () => {},
      reset: () => {},
    };
  }

  let state = 'idle'; // idle | sending | sent | invalid | expired | verified
  let sessionCode = '';
  let sessionExpired = false;
  let verifiedPhoneKey = '';
  let countdownId = null;
  let secondsLeft = 0;

  const getPhoneKey = () => `${countryEl.value}:${cleanPhoneDigits(phoneEl.value)}`;

  const notify = () => {
    if (typeof options.onStateChange === 'function') {
      options.onStateChange(state, state === 'verified' && verifiedPhoneKey === getPhoneKey());
    }
  };

  const stopTimer = () => {
    if (countdownId !== null) {
      window.clearInterval(countdownId);
      countdownId = null;
    }
  };

  const startResendTimer = () => {
    stopTimer();
    secondsLeft = RESEND_SECONDS;
    if (resendBtn) resendBtn.disabled = true;
    if (resendTimerEl) {
      resendTimerEl.textContent = `Resend in ${secondsLeft}s`;
      resendTimerEl.hidden = false;
    }

    countdownId = window.setInterval(() => {
      secondsLeft -= 1;
      if (secondsLeft <= 0) {
        stopTimer();
        if (resendBtn) resendBtn.disabled = false;
        if (resendTimerEl) resendTimerEl.hidden = true;
      } else if (resendTimerEl) {
        resendTimerEl.textContent = `Resend in ${secondsLeft}s`;
      }
    }, 1000);
  };

  const setStatus = (type, message) => {
    if (!statusBox) return;
    if (!message) {
      statusBox.hidden = true;
      statusBox.textContent = '';
      return;
    }
    statusBox.hidden = false;
    statusBox.className =
      type === 'error'
        ? 'rounded-control border border-error bg-error-bg px-3.5 py-2.5 text-[14px] leading-[20px] text-error'
        : 'rounded-control border border-border-hairline bg-surface px-3.5 py-2.5 text-[14px] leading-[20px] text-forest';
    statusBox.textContent = message;
  };

  const syncGetOtpButton = () => {
    if (state === 'sending' || state === 'verified') {
      getOtpBtn.disabled = true;
      return;
    }
    const err = validatePhone(countryEl.value, phoneEl.value);
    getOtpBtn.disabled = Boolean(err);
  };

  const animateIn = (el) => {
    if (!el || !window.gsap || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    window.gsap.fromTo(
      el,
      { opacity: 0, y: 8 },
      { opacity: 1, y: 0, duration: 0.3, ease: 'power2.out', clearProps: 'transform,opacity' }
    );
  };

  const invalidateVerification = () => {
    stopTimer();
    sessionCode = '';
    sessionExpired = false;
    verifiedPhoneKey = '';
    state = 'idle';

    panel.hidden = true;
    panel.setAttribute('aria-hidden', 'true');
    if (verifiedBox) verifiedBox.hidden = true;
    if (otpInput) {
      otpInput.value = '';
      otpInput.setAttribute('aria-invalid', 'false');
      otpInput.classList.remove('form-input-error');
    }
    setStatus('', '');
    phoneEl.disabled = false;
    countryEl.disabled = false;
    getOtpBtn.textContent = 'Get OTP';
    syncGetOtpButton();
    notify();
  };

  const handleSendOtp = async () => {
    const phoneErr = validatePhone(countryEl.value, phoneEl.value);
    if (phoneErr) {
      phoneEl.setAttribute('aria-invalid', 'true');
      phoneEl.classList.add('form-input-error');
      if (phoneErrorEl) {
        phoneErrorEl.textContent = phoneErr;
        phoneErrorEl.hidden = false;
      }
      syncGetOtpButton();
      return;
    }

    if (phoneErrorEl) {
      phoneErrorEl.textContent = '';
      phoneErrorEl.hidden = true;
    }
    phoneEl.setAttribute('aria-invalid', 'false');
    phoneEl.classList.remove('form-input-error');

    state = 'sending';
    sessionExpired = false;
    getOtpBtn.disabled = true;
    getOtpBtn.textContent = 'Sending...';
    if (resendBtn) resendBtn.disabled = true;
    if (requirementNoteEl) requirementNoteEl.hidden = true;
    setStatus('info', 'Simulating OTP request (development mock mode — no WhatsApp message sent)...');
    notify();

    try {
      const result = await mockOtpAdapter.send({
        countryCode: countryEl.value,
        phone: cleanPhoneDigits(phoneEl.value),
      });

      if (!result.ok) throw new Error('Mock OTP send failed');

      sessionCode = result.mockTestCode;
      state = 'sent';

      if (maskedPhoneEl) maskedPhoneEl.textContent = result.maskedPhone;
      if (mockBannerEl) mockBannerEl.textContent = sessionCode;
      if (otpInput) {
        otpInput.value = '';
        otpInput.disabled = false;
        otpInput.classList.remove('form-input-error');
        otpInput.setAttribute('aria-invalid', 'false');
      }
      if (verifyBtn) verifyBtn.disabled = false;

      phoneEl.disabled = true;
      countryEl.disabled = true;
      getOtpBtn.textContent = 'OTP Sent';
      getOtpBtn.disabled = true;

      if (verifiedBox) verifiedBox.hidden = true;
      panel.hidden = false;
      panel.setAttribute('aria-hidden', 'false');
      setStatus('', '');
      animateIn(panel);
      startResendTimer();

      if (otpInput) {
        window.requestAnimationFrame(() => otpInput.focus({ preventScroll: true }));
      }
      notify();
    } catch {
      state = 'idle';
      getOtpBtn.textContent = 'Get OTP';
      syncGetOtpButton();
      setStatus('error', 'Unable to initiate mock OTP. Please try again.');
      notify();
    }
  };

  const handleVerifyOtp = async () => {
    if (!otpInput || (state !== 'sent' && state !== 'invalid' && state !== 'expired')) return;

    const entered = cleanPhoneDigits(otpInput.value);
    if (entered.length !== 6) {
      state = 'invalid';
      otpInput.setAttribute('aria-invalid', 'true');
      otpInput.classList.add('form-input-error');
      setStatus('error', 'Please enter the 6-digit mock verification code shown above.');
      notify();
      return;
    }

    if (verifyBtn) {
      verifyBtn.disabled = true;
      verifyBtn.textContent = 'Verifying...';
    }

    const result = await mockOtpAdapter.verify({
      enteredCode: entered,
      expectedCode: sessionCode,
      isExpired: sessionExpired,
    });

    if (verifyBtn) {
      verifyBtn.textContent = 'Verify OTP';
    }

    if (result.ok) {
      stopTimer();
      state = 'verified';
      verifiedPhoneKey = getPhoneKey();

      panel.hidden = true;
      panel.setAttribute('aria-hidden', 'true');
      setStatus('', '');

      if (verifiedBox) {
        verifiedBox.hidden = false;
        if (verifiedTextEl) {
          verifiedTextEl.textContent = `${maskPhoneNumber(countryEl.value, phoneEl.value)} — mock verified for UI testing.`;
        }
        animateIn(verifiedBox);
      }

      if (requirementNoteEl) requirementNoteEl.hidden = true;
      getOtpBtn.textContent = 'Verified';
      getOtpBtn.disabled = true;
      notify();
    } else if (result.reason === 'expired') {
      stopTimer();
      state = 'expired';
      otpInput.setAttribute('aria-invalid', 'true');
      otpInput.classList.add('form-input-error');
      if (verifyBtn) verifyBtn.disabled = true;
      if (resendBtn) resendBtn.disabled = false;
      if (resendTimerEl) resendTimerEl.hidden = true;
      setStatus('error', 'Your mock OTP has expired. Please request a new OTP.');
      notify();
    } else {
      state = 'invalid';
      otpInput.setAttribute('aria-invalid', 'true');
      otpInput.classList.add('form-input-error');
      if (verifyBtn) verifyBtn.disabled = false;
      setStatus('error', 'Incorrect OTP. Please try again. Your other form details are preserved.');
      notify();
    }
  };

  // Wire events
  phoneEl.addEventListener('input', () => {
    if (state === 'verified' && verifiedPhoneKey !== getPhoneKey()) {
      invalidateVerification();
    }
    if (phoneErrorEl && !validatePhone(countryEl.value, phoneEl.value)) {
      phoneErrorEl.textContent = '';
      phoneErrorEl.hidden = true;
      phoneEl.classList.remove('form-input-error');
      phoneEl.setAttribute('aria-invalid', 'false');
    }
    syncGetOtpButton();
  });

  countryEl.addEventListener('change', () => {
    // Changing country code MUST invalidate prior verification and re-validate
    if (state !== 'idle') {
      invalidateVerification();
    }
    const err = phoneEl.value.trim() ? validatePhone(countryEl.value, phoneEl.value) : '';
    if (err) {
      phoneEl.setAttribute('aria-invalid', 'true');
      phoneEl.classList.add('form-input-error');
      if (phoneErrorEl) {
        phoneErrorEl.textContent = err;
        phoneErrorEl.hidden = false;
      }
    } else if (phoneErrorEl) {
      phoneErrorEl.textContent = '';
      phoneErrorEl.hidden = true;
      phoneEl.classList.remove('form-input-error');
      phoneEl.setAttribute('aria-invalid', 'false');
    }
    syncGetOtpButton();
  });

  getOtpBtn.addEventListener('click', handleSendOtp);

  if (verifyBtn) verifyBtn.addEventListener('click', handleVerifyOtp);

  if (otpInput) {
    otpInput.addEventListener('input', () => {
      otpInput.value = cleanPhoneDigits(otpInput.value).slice(0, 6);
      if (state === 'invalid') {
        otpInput.classList.remove('form-input-error');
        otpInput.setAttribute('aria-invalid', 'false');
      }
    });
    otpInput.addEventListener('keydown', (event) => {
      if (event.key === 'Enter') {
        event.preventDefault();
        handleVerifyOtp();
      }
    });
  }

  if (resendBtn) {
    resendBtn.addEventListener('click', () => {
      if (!resendBtn.disabled) handleSendOtp();
    });
  }

  if (simulateExpireBtn) {
    simulateExpireBtn.addEventListener('click', () => {
      if (state === 'sent' || state === 'invalid') {
        stopTimer();
        sessionExpired = true;
        state = 'expired';
        if (verifyBtn) verifyBtn.disabled = true;
        if (resendBtn) resendBtn.disabled = false;
        if (resendTimerEl) resendTimerEl.hidden = true;
        setStatus('error', 'Your mock OTP has expired. Please request a new OTP.');
        notify();
      }
    });
  }

  const handleChangeNumber = () => {
    invalidateVerification();
    window.requestAnimationFrame(() => phoneEl.focus({ preventScroll: true }));
  };

  if (changeNumberBtn) changeNumberBtn.addEventListener('click', handleChangeNumber);
  if (verifiedChangeBtn) verifiedChangeBtn.addEventListener('click', handleChangeNumber);

  syncGetOtpButton();

  return {
    isVerified: () => state === 'verified' && verifiedPhoneKey === getPhoneKey(),
    getVerifiedPhone: () => (state === 'verified' ? verifiedPhoneKey : ''),
    requireVerificationError: () => {
      if (requirementNoteEl) {
        requirementNoteEl.hidden = false;
        requirementNoteEl.textContent = 'Please complete mock WhatsApp OTP verification before submitting.';
      }
    },
    reset: () => invalidateVerification(),
  };
}
