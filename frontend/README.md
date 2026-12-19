# Keshar Ayurved — Frontend Handoff Documentation

Frontend website for **Keshar Ayurved Panchakarm Clinic** (Indore, Madhya Pradesh, India), led by **Dr. Dharmendra Lodhi**.

Built strictly with:
- **HTML5**
- **CSS3**
- **Tailwind CSS v4** (`@tailwindcss/cli` build pipeline — no Play CDN)
- **Vanilla JavaScript** (ES Modules)
- **GSAP + ScrollTrigger**
- **Lucide Icons**

No React, Next.js, Vue, Angular, TypeScript, Bootstrap, or jQuery.

---

## Project Structure

```text
frontend/
├── index.html                        # Complete responsive website (Phases 01–10)
├── package.json                      # Build/watch/serve scripts & dependencies
├── README.md                         # Final handoff documentation
├── scripts/
│   └── copy-vendor.mjs               # Copies GSAP, ScrollTrigger, and Lucide locally
├── assets/
│   ├── images/                       # Editorial placeholder visuals (5 JPEGs, 297 KB total)
│   │   ├── hero-ayurveda.jpg
│   │   ├── about-clinic-placeholder.jpg
│   │   ├── treatment-panchakarma-room.jpg
│   │   ├── treatment-herbal-oil.jpg
│   │   └── treatment-herbs.jpg
│   ├── icons/                        # Figma brand logo SVGs & favicon
│   │   ├── favicon.svg
│   │   ├── logo-mark.svg
│   │   └── logo-mark-reversed.svg
│   └── fonts/                        # Notes for optional self-hosted webfonts
├── components/
│   └── README.md
├── css/
│   ├── input.css                     # Tailwind v4 @theme tokens, CSS variables, components
│   └── style.css                     # Compiled minified stylesheet
└── js/
    ├── main.js                       # Entry point initializing all modules
    ├── utils.js                      # Shared DOM, scroll, debounce, reduced-motion helpers
    ├── navbar.js                     # Sticky navbar, mobile drawer, scroll-spy
    ├── treatments.js                 # Placeholder treatment catalogue & detail modal
    ├── gallery.js                    # 6-slot gallery & keyboard/touch lightbox
    ├── validation.js                 # Pure JS appointment form validation rules
    ├── otp.js                        # Mock WhatsApp OTP state machine & adapter interface
    ├── appointment.js                # Appointment form orchestrator (mock submission)
    ├── animations.js                 # GSAP + ScrollTrigger section reveals & resize refresh
    └── vendor/                       # Local browser bundles (copied from node_modules)
```

---

## Implemented Sections & Anchor Map

| Section | Anchor | Status |
|---|---|---|
| Sticky Navbar + Mobile/Tablet Drawer | — | Complete (7 links + `Book Appointment` CTA) |
| Hero & Factual Trust Indicators | `#home` | Complete (placeholder hero editorial visual) |
| About Clinic | `#about` | Complete (placeholder interior visual) |
| Doctor Profile (Dr. Dharmendra Lodhi) | `#doctor` | Complete (MD, BAMS · Reg. `55224` · `2014`; portrait placeholder) |
| Clinic Address & Timings Strip | `#clinic-timings` | Complete (verified address & hours) |
| Treatments & Panchakarma + Modal | `#treatments` | Complete (8 placeholder therapies pending confirmation) |
| Why Choose Us | `#why-choose-us` | Complete (4 factual consultation-led principles) |
| Patient Journey | `#patient-journey` | Complete (5-step responsive connected timeline) |
| Clinic Gallery + Lightbox | `#gallery` | Complete (2 text placeholders + 4 editorial visuals; swipe & keyboard) |
| Testimonials / Reviews | `#testimonials` | Complete (honest placeholders awaiting verified reviews) |
| Appointment Booking + Mock OTP | `#appointment` | Complete (frontend-only mock; no backend calls) |
| Location, Map, Hours & Contact | `#contact` | Complete (verified address/hours; phone/email placeholders) |
| Footer (dynamic year copyright) | `<footer>` | Complete (no fake legal or social links) |

*(Note: A Consultation FAQs accordion present in the 14-section Figma combined board was not part of Phases 1–8 and can be added separately if approved.)*

---

## Design System Tokens

| Token | Hex | Variable |
|---|---|---|
| Forest Green | `#24483F` | `--ka-forest-green` / `--color-forest` |
| Forest Green Hover | `#11362E` | `--ka-forest-green-hover` / `--color-forest-hover` |
| Muted Sage | `#718678` | `--ka-muted-sage` / `--color-sage-muted` |
| Pale Sage | `#E8EFE9` | `--ka-pale-sage` / `--color-sage-pale` |
| Warm Off-White | `#F7F7F2` | `--ka-warm-off-white` / `--color-canvas` |
| White Surface | `#FFFFFF` | `--ka-white` / `--color-surface` |
| Warm Accent | `#B58A60` | `--ka-warm-accent` / `--color-accent` |
| Primary Text | `#202820` | `--ka-text-primary` / `--color-ink` |
| Secondary Text | `#66716A` | `--ka-text-secondary` / `--color-ink-secondary` |
| Borders | `#E1E6DF` | `--ka-border` / `--color-border-hairline` |
| Validation Error | `#AA3434` / `#FFEDEB` | `--ka-error` / `--ka-error-bg` |

**Typography:** `DM Serif Display` (headings) and `Inter` (body, UI, navigation, form controls).

---

## Setup & Commands

From the `frontend/` directory:

```bash
npm install          # Install Tailwind CSS v4 CLI, GSAP, and Lucide Icons
npm run build        # Copy vendor JS bundles and compile minified css/style.css
npm run dev:css      # Watch and recompile Tailwind CSS during development
npm run serve        # Serve locally on http://localhost:5173
```

---

## Mock OTP & Backend Integration Guide

The current appointment flow is **strictly a frontend prototype**:
- **No real WhatsApp OTP is sent** and **no hardcoded OTP (e.g. `123456`) is used**. An ephemeral random 6-digit test code is generated locally with `crypto.getRandomValues` strictly for UI testing.
- **No appointment request is persisted** and **no backend APIs are called**.
- To connect the real backend later:
  1. Replace `mockOtpAdapter` in `js/otp.js` with real `send()` / `verify()` calls to your backend's WhatsApp OTP endpoints (with server-side expiry, rate limiting, and attempt limits).
  2. Replace the simulated submission timeout in `js/appointment.js` with a `POST` call to your appointment API endpoint.
  3. Remove the **Development Mock Mode** notice box and `#apt-simulate-error` testing toggle from `index.html`.
  4. Never place WhatsApp Business API secrets or Google Places API keys inside frontend JavaScript.

---

## Pre-Launch Content & Asset Replacement Checklist

Before publishing to production, supply and replace:
- [ ] Verified clinic **phone number**, **WhatsApp number**, and **official email** (enable `tel:`, `wa.me/`, and `mailto:` links in `#contact` and `<footer>`)
- [ ] Verified portrait photograph of **Dr. Dharmendra Lodhi** (`#doctor`)
- [ ] 6 authentic clinic photographs for `#gallery` (Exterior, Reception & Waiting Area, Consultation Room, Panchakarma Treatment Room, Ayurvedic Therapy Setup, Herbal Preparations)
- [ ] Authentic editorial replacements for Hero, About Clinic, Treatments, Why Choose Us, and Appointment visuals
- [ ] Clinic-confirmed **treatment catalogue**, **consultation types**, and **available time slots**
- [ ] Verified patient testimonials & authorized Google Reviews backend endpoint (never fabricate reviews or ratings)
- [ ] Exact clinic entrance pin verification in Google Maps
- [ ] Final production domain for `<link rel="canonical">`, `og:url`, and `og:image`
- [ ] Legal pages (`Privacy Policy`, `Terms & Conditions`) before adding footer links
