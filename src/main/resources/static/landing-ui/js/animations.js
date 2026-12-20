/**
 * Keshar Ayurved — Reusable GSAP & ScrollTrigger Animation Utilities
 *
 * Safety principles:
 * - Content is NEVER hidden in CSS by default; if JS or GSAP fails to load,
 *   all elements remain fully visible with zero layout shift.
 * - Strictly respects prefers-reduced-motion.
 * - Uses transform + opacity only for GPU-accelerated, layout-safe motion.
 */

import { prefersReducedMotion, qsa, debounce } from './utils.js';

const DEFAULT_EASE = 'power2.out';
const DEFAULT_SCROLL_START = 'top 88%';

/**
 * Retrieve GSAP and register ScrollTrigger safely if available.
 * @returns {{ gsap: any, ScrollTrigger: any } | null}
 */
function getGsap() {
  if (typeof window === 'undefined' || !window.gsap) {
    return null;
  }

  const gsap = window.gsap;
  const ScrollTrigger = window.ScrollTrigger || null;

  if (ScrollTrigger && typeof gsap.registerPlugin === 'function') {
    gsap.registerPlugin(ScrollTrigger);
  }

  return { gsap, ScrollTrigger };
}

/**
 * Resolve element(s) from a CSS selector, Element, or NodeList/Array.
 * @param {string | Element | Element[]} target
 * @returns {Element[]}
 */
function resolveTargets(target) {
  if (!target) return [];
  if (typeof target === 'string') return qsa(target);
  if (target instanceof Element) return [target];
  return Array.from(target).filter((el) => el instanceof Element);
}

/**
 * Internal helper for scroll-triggered or immediate from-to animations.
 * Uses clearProps so elements settle into their native CSS state.
 * @param {string | Element | Element[]} target
 * @param {Record<string, any>} fromVars
 * @param {Record<string, any>} [options]
 */
function animateReveal(target, fromVars, options = {}) {
  const elements = resolveTargets(target);
  if (elements.length === 0) return;

  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;
  const {
    duration = 0.7,
    delay = 0,
    ease = DEFAULT_EASE,
    stagger = 0,
    trigger = null,
    start = DEFAULT_SCROLL_START,
    immediate = false,
  } = options;

  elements.forEach((el, index) => {
    const config = {
      opacity: 1,
      x: 0,
      y: 0,
      duration,
      delay: delay + (stagger ? index * stagger : 0),
      ease,
      clearProps: 'transform,opacity',
    };

    if (!immediate && ScrollTrigger) {
      config.scrollTrigger = {
        trigger: trigger || el,
        start,
        once: true,
      };
    }

    gsap.fromTo(el, { opacity: 0, ...fromVars }, config);
  });
}

/**
 * Fade up reveal utility.
 * @param {string | Element | Element[]} target
 * @param {Record<string, any>} [options]
 */
export function fadeUp(target, options = {}) {
  const distance = options.distance ?? 20;
  animateReveal(target, { y: distance }, options);
}

/**
 * Fade in reveal utility.
 * @param {string | Element | Element[]} target
 * @param {Record<string, any>} [options]
 */
export function fadeIn(target, options = {}) {
  animateReveal(target, { y: 0, x: 0 }, options);
}

/**
 * Slide from left reveal utility.
 * @param {string | Element | Element[]} target
 * @param {Record<string, any>} [options]
 */
export function slideFromLeft(target, options = {}) {
  const distance = options.distance ?? 24;
  animateReveal(target, { x: -distance }, options);
}

/**
 * Slide from right reveal utility.
 * @param {string | Element | Element[]} target
 * @param {Record<string, any>} [options]
 */
export function slideFromRight(target, options = {}) {
  const distance = options.distance ?? 24;
  animateReveal(target, { x: distance }, options);
}

/**
 * Staggered card reveal utility for grids and lists.
 * @param {string | Element | Element[]} containerOrCards
 * @param {Record<string, any>} [options]
 */
export function staggerCards(containerOrCards, options = {}) {
  const cards = resolveTargets(containerOrCards);
  if (cards.length === 0) return;

  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;
  const {
    duration = 0.65,
    distance = 18,
    stagger = 0.08,
    ease = DEFAULT_EASE,
    start = DEFAULT_SCROLL_START,
    trigger = null,
    immediate = false,
  } = options;

  const tweenVars = {
    opacity: 1,
    y: 0,
    duration,
    stagger,
    ease,
    clearProps: 'transform,opacity',
  };

  if (!immediate && ScrollTrigger) {
    tweenVars.scrollTrigger = {
      trigger: trigger || cards[0],
      start,
      once: true,
    };
  }

  gsap.fromTo(cards, { opacity: 0, y: distance }, tweenVars);
}

/**
 * Initialize declarative data-animate attributes across the document.
 * Phase 01 registers subtle foundation hooks only; section-specific timelines
 * will be composed in Phases 02+.
 */
export function initAnimations() {
  if (prefersReducedMotion()) return;
  if (!getGsap()) return;

  fadeUp('[data-animate="fade-up"]');
  fadeIn('[data-animate="fade-in"]');
  slideFromLeft('[data-animate="slide-left"]');
  slideFromRight('[data-animate="slide-right"]');

  const staggerGroups = qsa('[data-animate-group="cards"]');
  staggerGroups.forEach((group) => {
    const items = qsa('[data-animate-item]', group);
    if (items.length > 0) {
      staggerCards(items, { trigger: group });
    }
  });
}

/**
 * Phase 02 — Subtle, editorial entrance animations for Navbar & Hero only.
 * Respects prefers-reduced-motion and clears inline transform/opacity after completion
 * so elements settle cleanly into their native CSS layout with zero shift.
 */
export function initHeroAnimations() {
  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;

  // Gentle Navbar entrance
  const header = document.querySelector('#site-header');
  if (header) {
    gsap.fromTo(
      header,
      { opacity: 0, y: -8 },
      { opacity: 1, y: 0, duration: 0.5, ease: DEFAULT_EASE, clearProps: 'transform,opacity' }
    );
  }

  // Hero sequential timeline (subtle, calm, healthcare-appropriate)
  const eyebrow = document.querySelector('[data-hero="eyebrow"]');
  const heading = document.querySelector('[data-hero="heading"]');
  const description = document.querySelector('[data-hero="description"]');
  const ctas = qsa('[data-hero="cta"]');
  const location = document.querySelector('[data-hero="location"]');
  const heroMedia = document.querySelector('[data-hero="media"]');

  const tl = gsap.timeline({ defaults: { ease: DEFAULT_EASE } });

  if (eyebrow) {
    tl.fromTo(
      eyebrow,
      { opacity: 0 },
      { opacity: 1, duration: 0.5, clearProps: 'opacity' },
      0.08
    );
  }

  if (heading) {
    tl.fromTo(
      heading,
      { opacity: 0, y: 18 },
      { opacity: 1, y: 0, duration: 0.65, clearProps: 'transform,opacity' },
      0.16
    );
  }

  if (description) {
    tl.fromTo(
      description,
      { opacity: 0, y: 14 },
      { opacity: 1, y: 0, duration: 0.6, clearProps: 'transform,opacity' },
      0.28
    );
  }

  if (ctas.length > 0) {
    tl.fromTo(
      ctas,
      { opacity: 0, y: 12 },
      { opacity: 1, y: 0, duration: 0.55, stagger: 0.08, clearProps: 'transform,opacity' },
      0.38
    );
  }

  if (location) {
    tl.fromTo(
      location,
      { opacity: 0 },
      { opacity: 1, duration: 0.5, clearProps: 'opacity' },
      0.52
    );
  }

  if (heroMedia) {
    tl.fromTo(
      heroMedia,
      { opacity: 0, scale: 0.985 },
      { opacity: 1, scale: 1, duration: 0.8, clearProps: 'transform,opacity' },
      0.2
    );
  }

  // Trust indicators gentle stagger reveal
  const trustItems = qsa('[data-hero="trust-item"]');
  if (trustItems.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.55,
      stagger: 0.07,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };

    if (ScrollTrigger) {
      vars.scrollTrigger = {
        trigger: '[data-hero="trust-strip"]',
        start: 'top 92%',
        once: true,
      };
    }

    gsap.fromTo(trustItems, { opacity: 0, y: 12 }, vars);
  }
}

/**
 * Phase 03 — Subtle ScrollTrigger reveals for About Clinic & Doctor Profile only.
 * Reuses safe transform/opacity helpers and leaves Phase 02 animations untouched.
 */
export function initAboutAndDoctorAnimations() {
  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;

  // About Clinic image gentle reveal
  const aboutMedia = document.querySelector('[data-about="media"]');
  if (aboutMedia) {
    const vars = {
      opacity: 1,
      y: 0,
      scale: 1,
      duration: 0.75,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '#about', start: 'top 82%', once: true };
    }
    gsap.fromTo(aboutMedia, { opacity: 0, y: 16, scale: 0.985 }, vars);
  }

  // About Clinic heading & text stagger
  const aboutItems = qsa('[data-about="item"]');
  if (aboutItems.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.6,
      stagger: 0.08,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '[data-about="content"]', start: 'top 84%', once: true };
    }
    gsap.fromTo(aboutItems, { opacity: 0, y: 16 }, vars);
  }

  // Doctor portrait placeholder reveal
  const doctorMedia = document.querySelector('[data-doctor="media"]');
  if (doctorMedia) {
    const vars = {
      opacity: 1,
      y: 0,
      scale: 1,
      duration: 0.7,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '#doctor', start: 'top 82%', once: true };
    }
    gsap.fromTo(doctorMedia, { opacity: 0, y: 16, scale: 0.985 }, vars);
  }

  // Doctor profile copy reveal
  const doctorItems = qsa('[data-doctor="item"]');
  if (doctorItems.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.6,
      stagger: 0.07,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '[data-doctor="content"]', start: 'top 84%', once: true };
    }
    gsap.fromTo(doctorItems, { opacity: 0, y: 16 }, vars);
  }

  // Doctor verified credential cards stagger
  const doctorCreds = qsa('[data-doctor="credential"]');
  if (doctorCreds.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.55,
      stagger: 0.07,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '[data-doctor="credentials"]', start: 'top 88%', once: true };
    }
    gsap.fromTo(doctorCreds, { opacity: 0, y: 12 }, vars);
  }

  // Clinic address & timings strip subtle reveal
  const timingsStrip = document.querySelector('[data-doctor="timings"]');
  if (timingsStrip) {
    fadeUp(timingsStrip, { distance: 12, duration: 0.55, start: 'top 92%' });
  }
}

/**
 * Phase 04 — Subtle ScrollTrigger reveals for Treatments & Panchakarma only.
 * Leaves Phase 02 & Phase 03 animations completely untouched.
 */
export function initTreatmentsAnimations() {
  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;

  const introBlocks = qsa('[data-treatments="intro"]');
  if (introBlocks.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.6,
      stagger: 0.1,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '#treatments', start: 'top 84%', once: true };
    }
    gsap.fromTo(introBlocks, { opacity: 0, y: 16 }, vars);
  }

  const overviewCopy = document.querySelector('[data-treatments="overview-copy"]');
  if (overviewCopy) {
    fadeUp(overviewCopy, { distance: 16, duration: 0.65, start: 'top 85%' });
  }

  const overviewMedia = document.querySelector('[data-treatments="overview-media"]');
  if (overviewMedia) {
    const vars = {
      opacity: 1,
      y: 0,
      scale: 1,
      duration: 0.75,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: overviewMedia, start: 'top 85%', once: true };
    }
    gsap.fromTo(overviewMedia, { opacity: 0, y: 16, scale: 0.985 }, vars);
  }

  const catalogHead = document.querySelector('[data-treatments="catalog-head"]');
  if (catalogHead) {
    fadeUp(catalogHead, { distance: 14, duration: 0.6, start: 'top 86%' });
  }

  const cards = qsa('[data-treatment-card]');
  if (cards.length > 0) {
    staggerCards(cards, {
      trigger: '[data-treatments="grid"]',
      distance: 16,
      duration: 0.55,
      stagger: 0.06,
      start: 'top 86%',
    });
  }

  const ctaBanner = document.querySelector('[data-treatments="cta-banner"]');
  if (ctaBanner) {
    fadeUp(ctaBanner, { distance: 14, duration: 0.6, start: 'top 90%' });
  }
}

/**
 * Phase 05 — Subtle ScrollTrigger reveals for Why Choose Us & Patient Journey only.
 * Leaves Phases 02–04 animations completely untouched.
 */
export function initWhyAndJourneyAnimations() {
  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;

  // Why Choose Us left column
  const whyLeft = document.querySelector('[data-why="left"]');
  if (whyLeft) {
    fadeUp(whyLeft, { distance: 16, duration: 0.65, start: 'top 84%' });
  }

  // Why Choose Us editorial principle rows
  const whyItems = qsa('[data-why="item"]');
  if (whyItems.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.55,
      stagger: 0.08,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '[data-why="list"]', start: 'top 84%', once: true };
    }
    gsap.fromTo(whyItems, { opacity: 0, y: 14 }, vars);
  }

  // Patient Journey split header
  const journeyHeads = qsa('[data-journey="head"]');
  if (journeyHeads.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.6,
      stagger: 0.1,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '#patient-journey', start: 'top 84%', once: true };
    }
    gsap.fromTo(journeyHeads, { opacity: 0, y: 16 }, vars);
  }

  // Gentle connector line draw (desktop horizontal / mobile vertical)
  const lineX = document.querySelector('[data-journey="line-x"]');
  if (lineX && window.innerWidth >= 1024) {
    const vars = {
      scaleX: 1,
      duration: 0.9,
      ease: 'power2.inOut',
      clearProps: 'transform',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '[data-journey="timeline"]', start: 'top 85%', once: true };
    }
    gsap.fromTo(lineX, { scaleX: 0 }, vars);
  }

  const lineY = document.querySelector('[data-journey="line-y"]');
  if (lineY && window.innerWidth < 1024) {
    const vars = {
      scaleY: 1,
      duration: 0.9,
      ease: 'power2.inOut',
      clearProps: 'transform',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '[data-journey="timeline"]', start: 'top 85%', once: true };
    }
    gsap.fromTo(lineY, { scaleY: 0 }, vars);
  }

  // Patient Journey 5 steps sequential reveal
  const steps = qsa('[data-journey="step"]');
  if (steps.length > 0) {
    staggerCards(steps, {
      trigger: '[data-journey="timeline"]',
      distance: 14,
      duration: 0.55,
      stagger: 0.08,
      start: 'top 85%',
    });
  }

  // Journey CTA banner
  const ctaBanner = document.querySelector('[data-journey="cta-banner"]');
  if (ctaBanner) {
    fadeUp(ctaBanner, { distance: 14, duration: 0.6, start: 'top 90%' });
  }
}

/**
 * Phase 06 — Subtle ScrollTrigger reveals for Clinic Gallery & Testimonials only.
 * Leaves Phases 02–05 animations completely untouched.
 */
export function initGalleryAndReviewsAnimations() {
  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;

  // Gallery header
  const galleryHead = document.querySelector('[data-gallery="head"]');
  if (galleryHead) {
    fadeUp(galleryHead, { distance: 16, duration: 0.6, start: 'top 84%' });
  }

  // Gallery cards stagger
  const galleryCards = qsa('[data-gallery="card"]');
  if (galleryCards.length > 0) {
    staggerCards(galleryCards, {
      trigger: '#gallery',
      distance: 16,
      duration: 0.55,
      stagger: 0.06,
      start: 'top 78%',
    });
  }

  // Reviews header
  const reviewHeads = qsa('[data-reviews="head"]');
  if (reviewHeads.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.6,
      stagger: 0.1,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '#testimonials', start: 'top 84%', once: true };
    }
    gsap.fromTo(reviewHeads, { opacity: 0, y: 16 }, vars);
  }

  // Google Reviews summary sidebar
  const reviewSummary = document.querySelector('[data-reviews="summary"]');
  if (reviewSummary) {
    fadeUp(reviewSummary, { distance: 16, duration: 0.6, start: 'top 86%' });
  }

  // Review placeholder cards stagger
  const reviewCards = qsa('[data-reviews="card"]');
  if (reviewCards.length > 0) {
    staggerCards(reviewCards, {
      trigger: '#testimonials',
      distance: 14,
      duration: 0.55,
      stagger: 0.07,
      start: 'top 82%',
    });
  }
}

/**
 * Phase 07 — Subtle ScrollTrigger reveals for Appointment Booking section only.
 * Leaves Phases 02–06 animations completely untouched.
 */
export function initAppointmentAnimations() {
  if (prefersReducedMotion()) return;

  const left = document.querySelector('[data-appointment="left"]');
  const card = document.querySelector('[data-appointment="card"]');

  if (left) {
    fadeUp(left, { distance: 16, duration: 0.65, start: 'top 84%' });
  }
  if (card) {
    fadeUp(card, { distance: 18, duration: 0.7, delay: 0.08, start: 'top 84%' });
  }
}

/**
 * Phase 08 — Subtle ScrollTrigger reveals for Location, Contact & Footer only.
 * Leaves Phases 02–07 animations completely untouched.
 */
export function initContactAndFooterAnimations() {
  if (prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine) return;

  const { gsap, ScrollTrigger } = engine;

  const heads = qsa('[data-contact="head"]');
  if (heads.length > 0) {
    const vars = {
      opacity: 1,
      y: 0,
      duration: 0.6,
      stagger: 0.1,
      ease: DEFAULT_EASE,
      clearProps: 'transform,opacity',
    };
    if (ScrollTrigger) {
      vars.scrollTrigger = { trigger: '#contact', start: 'top 84%', once: true };
    }
    gsap.fromTo(heads, { opacity: 0, y: 16 }, vars);
  }

  const items = qsa('[data-contact="item"]');
  if (items.length > 0) {
    staggerCards(items, {
      trigger: '#contact',
      distance: 14,
      duration: 0.55,
      stagger: 0.08,
      start: 'top 80%',
    });
  }

  const mapBox = document.querySelector('[data-contact="map"]');
  if (mapBox) {
    fadeUp(mapBox, { distance: 16, duration: 0.65, start: 'top 84%' });
  }

  const ctaBanner = document.querySelector('[data-contact="cta-banner"]');
  if (ctaBanner) {
    fadeUp(ctaBanner, { distance: 14, duration: 0.6, start: 'top 90%' });
  }

  const footer = document.querySelector('[data-footer="root"]');
  if (footer) {
    fadeIn(footer, { duration: 0.6, start: 'top 95%' });
  }
}

/**
 * Phase 09 — Keep ScrollTrigger positions accurate across resize & asset load.
 * Guarded against duplicate initialization.
 */
let refreshBound = false;
export function initScrollRefresh() {
  if (refreshBound || prefersReducedMotion()) return;

  const engine = getGsap();
  if (!engine || !engine.ScrollTrigger) return;

  refreshBound = true;
  const refresh = debounce(() => engine.ScrollTrigger.refresh(), 200);

  window.addEventListener('resize', refresh, { passive: true });
  window.addEventListener('load', () => engine.ScrollTrigger.refresh(), { once: true });
}
