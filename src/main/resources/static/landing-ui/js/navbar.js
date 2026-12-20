/**
 * Keshar Ayurved — Navbar & Mobile Navigation Drawer Controller
 * Pure Vanilla JavaScript (ES Module)
 *
 * Implements:
 * - Accessible mobile/tablet drawer toggle (click, Escape, backdrop, resize)
 * - Body scroll lock when drawer is open
 * - Sticky header subtle scrolled shadow state
 * - Smooth section anchor navigation with sticky header offset
 * - Active nav link synchronization
 */

import { qs, qsa, debounce, scrollToSection } from './utils.js';

const DESKTOP_BREAKPOINT = 1280;

/**
 * Swap the Lucide icon inside the mobile toggle button cleanly.
 * @param {HTMLElement} button
 * @param {'menu' | 'x'} iconName
 */
function setToggleIcon(button, iconName) {
  const iconContainer = qs('[data-menu-icon]', button);
  if (!iconContainer) return;

  const iconEl = document.createElement('i');
  iconEl.setAttribute('data-lucide', iconName);
  iconEl.setAttribute('class', 'w-[22px] h-[22px]');
  iconEl.setAttribute('aria-hidden', 'true');
  iconContainer.replaceChildren(iconEl);
  if (typeof window !== 'undefined' && window.lucide && typeof window.lucide.createIcons === 'function') {
    window.lucide.createIcons({ root: iconContainer });
  }
}

/**
 * Mark matching nav links active across both desktop and mobile nav lists.
 * @param {string} activeHash
 */
function setActiveNavLink(activeHash) {
  const desktopLinks = qsa('[data-nav-link]');
  desktopLinks.forEach((link) => {
    const isMatch = link.getAttribute('href') === activeHash;
    link.classList.toggle('nav-link-active', isMatch);
    if (isMatch) {
      link.setAttribute('aria-current', 'page');
    } else {
      link.removeAttribute('aria-current');
    }
  });

  const mobileLinks = qsa('[data-mobile-nav-link]');
  mobileLinks.forEach((link) => {
    const isMatch = link.getAttribute('href') === activeHash;
    link.classList.toggle('mobile-nav-link-active', isMatch);
    if (isMatch) {
      link.setAttribute('aria-current', 'page');
    } else {
      link.removeAttribute('aria-current');
    }
  });
}

/**
 * Initialize Navbar interactions and mobile navigation drawer.
 */
export function initNavbar() {
  const header = qs('#site-header');
  const toggleBtn = qs('#mobile-menu-toggle');
  const drawer = qs('#mobile-nav-drawer');
  const backdrop = qs('#mobile-nav-backdrop');

  if (!header) return;

  let isMenuOpen = false;

  const getHeaderOffset = () => header.getBoundingClientRect().height || 80;

  const openMenu = () => {
    if (!toggleBtn || !drawer || isMenuOpen) return;
    isMenuOpen = true;

    toggleBtn.setAttribute('aria-expanded', 'true');
    toggleBtn.setAttribute('aria-label', 'Close navigation menu');
    toggleBtn.classList.add('bg-sage-pale', 'text-forest');
    setToggleIcon(toggleBtn, 'x');

    drawer.hidden = false;
    drawer.setAttribute('aria-hidden', 'false');

    if (backdrop) {
      backdrop.hidden = false;
      backdrop.setAttribute('aria-hidden', 'false');
    }

    document.body.classList.add('overflow-hidden');

    // Focus the first link inside the drawer for keyboard users
    const firstLink = qs('a', drawer);
    if (firstLink) {
      window.requestAnimationFrame(() => firstLink.focus({ preventScroll: true }));
    }
  };

  const closeMenu = ({ restoreFocus = false } = {}) => {
    if (!toggleBtn || !drawer || !isMenuOpen) return;
    isMenuOpen = false;

    toggleBtn.setAttribute('aria-expanded', 'false');
    toggleBtn.setAttribute('aria-label', 'Open navigation menu');
    toggleBtn.classList.remove('bg-sage-pale', 'text-forest');
    setToggleIcon(toggleBtn, 'menu');

    drawer.hidden = true;
    drawer.setAttribute('aria-hidden', 'true');

    if (backdrop) {
      backdrop.hidden = true;
      backdrop.setAttribute('aria-hidden', 'true');
    }

    document.body.classList.remove('overflow-hidden');

    if (restoreFocus) {
      toggleBtn.focus({ preventScroll: true });
    }
  };

  if (toggleBtn && drawer) {
    toggleBtn.addEventListener('click', () => {
      if (isMenuOpen) {
        closeMenu();
      } else {
        openMenu();
      }
    });

    if (backdrop) {
      backdrop.addEventListener('click', () => closeMenu());
    }

    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape' && isMenuOpen) {
        closeMenu({ restoreFocus: true });
      }
    });

    window.addEventListener(
      'resize',
      debounce(() => {
        if (window.innerWidth >= DESKTOP_BREAKPOINT && isMenuOpen) {
          closeMenu();
        }
      }, 120)
    );
  }

  // Smooth anchor scrolling with sticky navbar offset + mobile drawer auto-close
  const anchorLinks = qsa('a[href^="#"]');
  anchorLinks.forEach((link) => {
    const href = link.getAttribute('href');
    if (!href || href === '#') return;

    link.addEventListener('click', (event) => {
      const target = qs(href);
      if (!target) return;

      event.preventDefault();

      const wasMobileMenuOpen = isMenuOpen;
      if (wasMobileMenuOpen) {
        closeMenu();
      }

      if (link.hasAttribute('data-nav-link') || link.hasAttribute('data-mobile-nav-link')) {
        setActiveNavLink(href);
      }

      scrollToSection(href, getHeaderOffset());
    });
  });

  // Subtle scrolled shadow on sticky header
  const updateScrolledState = () => {
    header.classList.toggle('is-scrolled', window.scrollY > 8);
  };
  updateScrolledState();
  window.addEventListener('scroll', updateScrolledState, { passive: true });

  // Active nav link scroll-spy (keeps underline accurate while scrolling)
  if (typeof window.IntersectionObserver === 'function') {
    const spyIds = ['#home', '#about', '#doctor', '#treatments', '#gallery', '#testimonials', '#contact'];
    const sections = spyIds.map((id) => qs(id)).filter(Boolean);

    if (sections.length > 0) {
      const visibleRatios = new Map();
      const observer = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) {
              visibleRatios.set(`#${entry.target.id}`, entry.intersectionRatio);
            } else {
              visibleRatios.delete(`#${entry.target.id}`);
            }
          });

          if (visibleRatios.size === 0) return;

          // Choose the visible section closest to top / highest visibility
          let bestId = null;
          let bestScore = -1;
          visibleRatios.forEach((ratio, id) => {
            if (ratio > bestScore) {
              bestScore = ratio;
              bestId = id;
            }
          });

          if (bestId) {
            setActiveNavLink(bestId);
          }
        },
        {
          rootMargin: '-20% 0px -55% 0px',
          threshold: [0.05, 0.25, 0.5],
        }
      );

      sections.forEach((section) => observer.observe(section));
    }
  }
}
