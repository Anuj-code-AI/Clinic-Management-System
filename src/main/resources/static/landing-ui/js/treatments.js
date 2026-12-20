/**
 * Keshar Ayurved — Treatments & Panchakarma Interactive Controller
 * Pure Vanilla JavaScript (ES Module)
 *
 * IMPORTANT — TEMPORARY PLACEHOLDER CATALOGUE:
 * The clinic's confirmed service catalogue has not yet been finalized.
 * Entries below mirror the approved Figma layout ("04 — Desktop: Treatments & Panchakarma")
 * with neutral, non-clinical descriptions. No prices, durations, outcomes, or
 * unverified medical benefits are invented.
 */

import { qs, qsa, scrollToSection } from './utils.js';

export const PLACEHOLDER_TREATMENTS = {
  abhyanga: {
    name: 'Abhyanga',
    image: '/landing-ui/assets/images/treatment-herbal-oil.jpg',
    alt: 'Editorial visual of traditional Ayurvedic herbal oil preparation (placeholder for Abhyanga)',
    overview:
      'Traditional Ayurvedic oil application procedure. Suitability and approach are determined during consultation.',
    note:
      'This entry is a temporary catalogue placeholder. Actual service availability and whether this procedure is appropriate are determined strictly during an in-person consultation with Dr. Dharmendra Lodhi.',
  },
  shirodhara: {
    name: 'Shirodhara',
    image: '/landing-ui/assets/images/treatment-panchakarma-room.jpg',
    alt: 'Editorial visual of a calm Ayurvedic therapy room (placeholder for Shirodhara)',
    overview:
      'Classical gentle oil-pouring therapy. Selected based on individual Ayurvedic assessment.',
    note:
      'This entry is a temporary catalogue placeholder. Actual service availability and suitability are confirmed only after physician evaluation at Keshar Ayurved Panchakarm Clinic.',
  },
  swedana: {
    name: 'Swedana',
    image: '/landing-ui/assets/images/treatment-herbs.jpg',
    alt: 'Editorial visual of natural Ayurvedic herbs and botanical ingredients (placeholder for Swedana)',
    overview:
      'Traditional herbal steam procedure. Administered only when indicated after physician evaluation.',
    note:
      'This entry is a temporary catalogue placeholder. Not every procedure is suitable for every patient; recommendations follow individual clinical assessment.',
  },
  vamana: {
    name: 'Vamana',
    image: '/landing-ui/assets/images/hero-ayurveda.jpg',
    alt: 'Editorial visual of brass Ayurvedic vessels and natural herbs (placeholder for Vamana)',
    overview:
      'Classical Panchakarma procedure placeholder. Planned and supervised solely through clinical consultation.',
    note:
      'This entry is a temporary catalogue placeholder pending clinic confirmation. Details, preparation, and suitability are discussed exclusively in consultation.',
  },
  virechana: {
    name: 'Virechana',
    image: '/landing-ui/assets/images/about-clinic-placeholder.jpg',
    alt: 'Editorial visual of a calm Ayurvedic consultation space (placeholder for Virechana)',
    overview:
      'Classical Panchakarma procedure placeholder. Suitability is assessed individually prior to scheduling.',
    note:
      'This entry is a temporary catalogue placeholder pending clinic confirmation. No procedure is scheduled without an individual physician evaluation.',
  },
  basti: {
    name: 'Basti',
    image: '/landing-ui/assets/images/treatment-herbal-oil.jpg',
    alt: 'Editorial visual of Ayurvedic oil preparations (placeholder for Basti)',
    overview:
      'Traditional medicated enema therapy placeholder. Guided by physician evaluation and patient needs.',
    note:
      'This entry is a temporary catalogue placeholder pending clinic confirmation. Clinical suitability and approach are determined during consultation.',
  },
  nasya: {
    name: 'Nasya',
    image: '/landing-ui/assets/images/treatment-herbs.jpg',
    alt: 'Editorial visual of Ayurvedic botanical ingredients (placeholder for Nasya)',
    overview:
      'Classical nasal administration procedure placeholder. Recommended only after clinical consultation.',
    note:
      'This entry is a temporary catalogue placeholder pending clinic confirmation. Speak with the clinic during consultation to confirm available offerings.',
  },
  raktamokshana: {
    name: 'Raktamokshana',
    image: '/landing-ui/assets/images/treatment-panchakarma-room.jpg',
    alt: 'Editorial visual of a hygienic Ayurvedic therapy environment (placeholder for Raktamokshana)',
    overview:
      'Classical Ayurvedic procedure placeholder. Considered strictly on individual physician assessment.',
    note:
      'This entry is a temporary catalogue placeholder pending clinic confirmation. Availability and clinical appropriateness are confirmed solely by Dr. Dharmendra Lodhi.',
  },
};

/**
 * Initialize Treatment card "Learn More" detail overlay.
 */
export function initTreatments() {
  const modal = qs('#treatment-modal');
  const backdrop = qs('#treatment-modal-backdrop');
  const closeButtons = qsa('[data-treatment-close]', modal || document);
  const triggers = qsa('[data-treatment-trigger]');
  const header = qs('#site-header');

  if (!modal || !backdrop || triggers.length === 0) return;

  const titleEl = qs('#treatment-modal-title', modal);
  const imageEl = qs('#treatment-modal-image', modal);
  const overviewEl = qs('#treatment-modal-overview', modal);
  const noteEl = qs('#treatment-modal-note', modal);
  const bookBtn = qs('[data-treatment-book]', modal);

  let activeTrigger = null;
  let activeCard = null;
  let isOpen = false;

  const clearCardSelection = () => {
    if (activeCard) {
      activeCard.classList.remove('border-forest', 'bg-sage-pale', 'ring-1', 'ring-forest');
      activeCard.classList.add('bg-surface', 'border-border-hairline');
      activeCard = null;
    }
  };

  const openModal = (key, triggerEl) => {
    const data = PLACEHOLDER_TREATMENTS[key];
    if (!data) return;

    activeTrigger = triggerEl;
    clearCardSelection();

    const card = triggerEl.closest('[data-treatment-card]');
    if (card) {
      card.classList.remove('bg-surface', 'border-border-hairline');
      card.classList.add('border-forest', 'bg-sage-pale', 'ring-1', 'ring-forest');
      activeCard = card;
    }

    if (titleEl) titleEl.textContent = data.name;
    if (imageEl) {
      imageEl.src = data.image;
      imageEl.alt = data.alt;
    }
    if (overviewEl) overviewEl.textContent = data.overview;
    if (noteEl) noteEl.textContent = data.note;

    backdrop.hidden = false;
    backdrop.setAttribute('aria-hidden', 'false');
    modal.hidden = false;
    modal.setAttribute('aria-hidden', 'false');
    document.body.classList.add('overflow-hidden');
    isOpen = true;

    const initialFocus = qs('[data-treatment-close]', modal);
    if (initialFocus) {
      window.requestAnimationFrame(() => initialFocus.focus({ preventScroll: true }));
    }
  };

  const closeModal = ({ restoreFocus = true } = {}) => {
    if (!isOpen) return;
    isOpen = false;

    modal.hidden = true;
    modal.setAttribute('aria-hidden', 'true');
    backdrop.hidden = true;
    backdrop.setAttribute('aria-hidden', 'true');
    document.body.classList.remove('overflow-hidden');
    clearCardSelection();

    if (restoreFocus && activeTrigger) {
      activeTrigger.focus({ preventScroll: true });
    }
    activeTrigger = null;
  };

  triggers.forEach((btn) => {
    btn.addEventListener('click', () => {
      const key = btn.getAttribute('data-treatment-trigger');
      if (key) openModal(key, btn);
    });
  });

  closeButtons.forEach((btn) => {
    btn.addEventListener('click', () => closeModal());
  });

  backdrop.addEventListener('click', () => closeModal());

  if (bookBtn) {
    bookBtn.addEventListener('click', (event) => {
      event.preventDefault();
      const offset = header ? header.getBoundingClientRect().height : 80;
      closeModal({ restoreFocus: false });
      scrollToSection('#appointment', offset);
    });
  }

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && isOpen) {
      closeModal();
    }
  });
}
