/**
 * Keshar Ayurved — Main Frontend Entry Point
 * Phase 08: Initializes Lucide icons, Navbar/Mobile Drawer, Treatment Modal,
 * Gallery Lightbox, dynamic footer year,
 * and Phase 02–08 GSAP animations.
 */

import { onReady, initIcons, qs } from './utils.js';
import { initNavbar } from './navbar.js';
import { initTreatments } from './treatments.js';
import { initGallery } from './gallery.js';
import {
  initHeroAnimations,
  initAboutAndDoctorAnimations,
  initTreatmentsAnimations,
  initWhyAndJourneyAnimations,
  initGalleryAndReviewsAnimations,
  initAppointmentAnimations,
  initContactAndFooterAnimations,
  initScrollRefresh,
} from './animations.js';

onReady(() => {
  initIcons();
  initNavbar();
  initTreatments();
  initGallery();

  // Dynamic current year in footer copyright notice
  const footerYear = qs('#footer-year');
  if (footerYear) {
    footerYear.textContent = String(new Date().getFullYear());
  }

  initHeroAnimations();
  initAboutAndDoctorAnimations();
  initTreatmentsAnimations();
  initWhyAndJourneyAnimations();
  initGalleryAndReviewsAnimations();
  initAppointmentAnimations();
  initContactAndFooterAnimations();
  initScrollRefresh();

  document.documentElement.dataset.kaReady = 'true';
});
