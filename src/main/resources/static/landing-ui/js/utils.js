/**
 * Keshar Ayurved — Shared DOM & Environment Utilities
 * Pure Vanilla JavaScript (ES Module)
 */

/**
 * Returns true when the user has requested reduced motion.
 * @returns {boolean}
 */
export function prefersReducedMotion() {
  return (
    typeof window !== 'undefined' &&
    typeof window.matchMedia === 'function' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches
  );
}

/**
 * Safely query a single element.
 * @param {string} selector
 * @param {ParentNode} [root=document]
 * @returns {Element | null}
 */
export function qs(selector, root = document) {
  return root.querySelector(selector);
}

/**
 * Safely query all matching elements as a real Array.
 * @param {string} selector
 * @param {ParentNode} [root=document]
 * @returns {Element[]}
 */
export function qsa(selector, root = document) {
  return Array.from(root.querySelectorAll(selector));
}

/**
 * Run a callback once the DOM is ready.
 * @param {() => void} callback
 */
export function onReady(callback) {
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', callback, { once: true });
  } else {
    callback();
  }
}

/**
 * Smoothly scroll to an element matching a section selector or hash,
 * respecting prefers-reduced-motion.
 * @param {string} targetSelector
 * @param {number} [offset=0]
 */
export function scrollToSection(targetSelector, offset = 0) {
  const target = qs(targetSelector);
  if (!target) return;

  const top = target.getBoundingClientRect().top + window.scrollY - offset;
  window.scrollTo({
    top: Math.max(0, top),
    behavior: prefersReducedMotion() ? 'auto' : 'smooth',
  });
}

/**
 * Simple debounce utility for resize/scroll listeners in future phases.
 * @template {(...args: any[]) => void} T
 * @param {T} fn
 * @param {number} [delay=150]
 * @returns {(...args: Parameters<T>) => void}
 */
export function debounce(fn, delay = 150) {
  let timer;
  return (...args) => {
    window.clearTimeout(timer);
    timer = window.setTimeout(() => fn(...args), delay);
  };
}

/**
 * Initialize Lucide icons if the library is loaded on window.
 */
export function initIcons() {
  if (typeof window !== 'undefined' && window.lucide && typeof window.lucide.createIcons === 'function') {
    window.lucide.createIcons();
  }
}
