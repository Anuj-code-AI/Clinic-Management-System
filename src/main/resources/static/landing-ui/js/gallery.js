/**
 * Keshar Ayurved — Clinic Gallery Lightbox Controller
 * Pure Vanilla JavaScript (ES Module)
 *
 * Implements Figma Frame "06 — Gallery Lightbox & Interaction States" (1:816):
 * - Opens clicked gallery item (supports both editorial images and clean placeholders)
 * - Previous / Next navigation (buttons + ArrowLeft / ArrowRight keys + swipe on touch)
 * - Close via button, Escape key, or clicking backdrop outside dialog
 * - Accessible focus management and body scroll lock
 */

import { qs, qsa } from './utils.js';

export const GALLERY_ITEMS = [
  {
    id: 'clinic-exterior',
    title: 'Clinic Exterior',
    subtitle: 'Placeholder — replace with verified clinic exterior photograph',
    isPlaceholder: true,
    icon: 'building-2',
    placeholderHeading: 'Clinic Exterior Photo Pending',
    placeholderText:
      'Replace with an authentic exterior photograph of Keshar Ayurved Panchakarm Clinic, Vindhyachal Nagar, Indore.',
  },
  {
    id: 'reception-area',
    title: 'Reception & Waiting Area',
    subtitle: 'Placeholder — replace with verified reception photograph',
    isPlaceholder: true,
    icon: 'armchair',
    placeholderHeading: 'Reception & Waiting Area Photo Pending',
    placeholderText:
      'Replace with an authentic photograph of the reception and patient waiting space at the Indore clinic.',
  },
  {
    id: 'consultation-room',
    title: 'Consultation Room',
    subtitle: 'Placeholder — replace with clinic photo',
    isPlaceholder: false,
    image: '/landing-ui/assets/images/about-clinic-placeholder.jpg',
    alt: 'Editorial visual representing a calm Ayurvedic consultation room (placeholder, replace with authentic clinic photo)',
  },
  {
    id: 'panchakarma-room',
    title: 'Panchakarma Treatment Room',
    subtitle: 'Placeholder — replace with clinic photo',
    isPlaceholder: false,
    image: '/landing-ui/assets/images/treatment-panchakarma-room.jpg',
    alt: 'Editorial visual representing a traditional Panchakarma treatment room (placeholder, replace with authentic clinic photo)',
  },
  {
    id: 'therapy-setup',
    title: 'Ayurvedic Therapy Setup',
    subtitle: 'Placeholder — replace with clinic photo',
    isPlaceholder: false,
    image: '/landing-ui/assets/images/hero-ayurveda.jpg',
    alt: 'Editorial visual of hammered brass Ayurvedic vessels and natural herbs (placeholder, replace with authentic clinic photo)',
  },
  {
    id: 'herbal-preparations',
    title: 'Herbal Ingredients & Preparations',
    subtitle: 'Placeholder — replace with clinic photo',
    isPlaceholder: false,
    image: '/landing-ui/assets/images/treatment-herbal-oil.jpg',
    alt: 'Editorial visual of traditional Ayurvedic herbal oil preparations (placeholder, replace with authentic clinic photo)',
  },
];

/**
 * Initialize accessible Clinic Gallery lightbox.
 */
export function initGallery() {
  const triggers = qsa('[data-gallery-index]');
  const modal = qs('#gallery-lightbox');
  const backdrop = qs('#gallery-lightbox-backdrop');

  if (triggers.length === 0 || !modal || !backdrop) return;

  const titleEl = qs('#lightbox-title', modal);
  const subtitleEl = qs('#lightbox-subtitle', modal);
  const counterEl = qs('#lightbox-counter', modal);
  const counterMobileEl = qs('#lightbox-counter-mobile', modal);
  const mediaContainer = qs('#lightbox-media', modal);
  const imageEl = qs('#lightbox-image', modal);
  const placeholderEl = qs('#lightbox-placeholder', modal);
  const placeholderHeadingEl = qs('#lightbox-placeholder-heading', modal);
  const placeholderTextEl = qs('#lightbox-placeholder-text', modal);
  const placeholderIconEl = qs('#lightbox-placeholder-icon', modal);
  const closeBtn = qs('[data-lightbox-close]', modal);
  const prevBtn = qs('[data-lightbox-prev]', modal);
  const nextBtn = qs('[data-lightbox-next]', modal);

  let currentIndex = 0;
  let lastTrigger = null;
  let isOpen = false;
  let touchStartX = null;

  const renderSlide = (index) => {
    const total = GALLERY_ITEMS.length;
    currentIndex = (index + total) % total;
    const item = GALLERY_ITEMS[currentIndex];
    const counterText = `${currentIndex + 1} / ${total}`;

    if (titleEl) titleEl.textContent = item.title;
    if (subtitleEl) subtitleEl.textContent = item.subtitle;
    if (counterEl) counterEl.textContent = counterText;
    if (counterMobileEl) counterMobileEl.textContent = counterText;

    if (item.isPlaceholder) {
      if (imageEl) imageEl.hidden = true;
      if (placeholderEl) placeholderEl.hidden = false;
      if (placeholderHeadingEl) placeholderHeadingEl.textContent = item.placeholderHeading;
      if (placeholderTextEl) placeholderTextEl.textContent = item.placeholderText;
      if (placeholderIconEl) {
        const iconEl = document.createElement('i');
        iconEl.setAttribute('data-lucide', item.icon || 'image');
        iconEl.setAttribute('class', 'w-9 h-9');
        iconEl.setAttribute('aria-hidden', 'true');
        placeholderIconEl.replaceChildren(iconEl);
        if (typeof window !== 'undefined' && window.lucide && typeof window.lucide.createIcons === 'function') {
          window.lucide.createIcons({ root: placeholderIconEl });
        }
      }
    } else {
      if (placeholderEl) placeholderEl.hidden = true;
      if (imageEl) {
        imageEl.src = item.image;
        imageEl.alt = item.alt;
        imageEl.hidden = false;
      }
    }
  };

  const openLightbox = (index, triggerEl) => {
    lastTrigger = triggerEl || null;
    renderSlide(index);

    backdrop.hidden = false;
    backdrop.setAttribute('aria-hidden', 'false');
    modal.hidden = false;
    modal.setAttribute('aria-hidden', 'false');
    document.body.classList.add('overflow-hidden');
    isOpen = true;

    if (window.gsap && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      const panel = qs('[data-lightbox-panel]', modal);
      if (panel) {
        window.gsap.fromTo(
          panel,
          { opacity: 0, scale: 0.97 },
          { opacity: 1, scale: 1, duration: 0.25, ease: 'power2.out', clearProps: 'transform,opacity' }
        );
      }
    }

    if (closeBtn) {
      window.requestAnimationFrame(() => closeBtn.focus({ preventScroll: true }));
    }
  };

  const closeLightbox = () => {
    if (!isOpen) return;
    isOpen = false;

    modal.hidden = true;
    modal.setAttribute('aria-hidden', 'true');
    backdrop.hidden = true;
    backdrop.setAttribute('aria-hidden', 'true');
    document.body.classList.remove('overflow-hidden');

    if (lastTrigger) {
      lastTrigger.focus({ preventScroll: true });
      lastTrigger = null;
    }
  };

  triggers.forEach((btn) => {
    btn.addEventListener('click', () => {
      const idx = Number.parseInt(btn.getAttribute('data-gallery-index') || '0', 10);
      openLightbox(Number.isNaN(idx) ? 0 : idx, btn);
    });
  });

  if (closeBtn) closeBtn.addEventListener('click', closeLightbox);
  if (prevBtn) prevBtn.addEventListener('click', () => renderSlide(currentIndex - 1));
  if (nextBtn) nextBtn.addEventListener('click', () => renderSlide(currentIndex + 1));

  // Click outside panel closes lightbox
  modal.addEventListener('click', (event) => {
    if (event.target === modal) closeLightbox();
  });
  backdrop.addEventListener('click', closeLightbox);

  // Keyboard navigation
  document.addEventListener('keydown', (event) => {
    if (!isOpen) return;
    if (event.key === 'Escape') {
      closeLightbox();
    } else if (event.key === 'ArrowLeft') {
      renderSlide(currentIndex - 1);
    } else if (event.key === 'ArrowRight') {
      renderSlide(currentIndex + 1);
    }
  });

  // Touch swipe navigation on mobile
  if (mediaContainer) {
    mediaContainer.addEventListener(
      'touchstart',
      (event) => {
        touchStartX = event.changedTouches[0]?.clientX ?? null;
      },
      { passive: true }
    );

    mediaContainer.addEventListener(
      'touchend',
      (event) => {
        if (touchStartX === null) return;
        const deltaX = (event.changedTouches[0]?.clientX ?? touchStartX) - touchStartX;
        touchStartX = null;
        if (Math.abs(deltaX) > 48) {
          renderSlide(deltaX > 0 ? currentIndex - 1 : currentIndex + 1);
        }
      },
      { passive: true }
    );
  }
}
