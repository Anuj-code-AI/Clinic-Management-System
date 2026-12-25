# Frontend Architecture & API Decisions

**Last Updated:** 2026-12-24

---

## 1. Landing Page Isolation
- `templates/landing-page.html` loads `/landing-ui/css/landing-ui.css` and `/landing-ui/js/**` exclusively. It does **not** load `/css/style.css` or `/css/portal.css`.
- All portal redesign styles and dark/light theme tokens will be scoped to `static/css/portal.css` (and portal-specific classes/attributes such as `html[data-portal-theme="dark"]` / `body.portal-body`) so that `landing-page.html`, `static/landing-ui/**`, `static/css/style.css`, and `static/js/landing.js` remain 100% untouched.

## 2. Shared Infrastructure Reuse
- **`static/js/api-client.js`**: Preserved as the single HTTP client (`ApiResponse<T>` unwrapping, `401` refresh via `/api/v1/auth/refresh` with `credentials: "include"`, `escapeHtml`, `ApiError`).
- **`static/js/auth.js`**: Preserved for `initPortalAuth`, `login`, `logout`, `fetchCurrentUser`, and `getPortalUrlForRole`.
- **`static/js/core/time.js`**: Preserved as the single clinic date/time utility (`Asia/Kolkata` default, `getTodayDate`, `formatLocalDate`, `formatLocalTime`, `formatTimestamp`).
- **Slice 1 Shared Portal Shell (`static/js/portal-ui.js`)**: Will centralize theme initialization/persistence (`localStorage` key `ayurcare_portal_theme`, respecting `prefers-color-scheme` on first visit, plus a tiny inline `<head>` snippet to prevent theme flash), toast/alert helpers, confirmation modal helpers, and mobile sidebar drawer toggling—so `admin.js`, `doctor.js`, and `staff.js` do not duplicate shell or theme logic.

## 3. Verified Backend Contracts & Constraints
- **Prescription Drafts**: `POST /api/v1/prescriptions` creates a draft with `queueEntryId`, `diagnosis`, `notes`, `followUpDate`. There is **no** backend endpoint to edit `diagnosis`/`notes`/`followUpDate` after creation; the UI must clearly reflect this (create draft, then add/remove items, then finalize or void).
- **Medicine Search & Stock Catalogue**: `GET /api/v1/stock/items` is accessible to `ADMIN`, `DOCTOR`, and `STAFF` and returns `{ id, name, unit, quantityOnHand, reorderLevel, expiryDate, lowStock, expired }`. In the Doctor dashboard (Slice 3), we will use this endpoint for medicine search/autocomplete and stock-level display, while still allowing free-text `medicineName` entry since `AddPrescriptionItemRequest` takes `medicineName` (not `stockItemId`). We will **not** fabricate dispensed/pending quantities or perform frontend stock deductions.
- **Staff Dispensing**: `PrescriptionController` is `@PreAuthorize("hasRole('DOCTOR')")` and there is no staff prescription-handoff endpoint. Staff dashboard (Slice 2) will focus on queue operations, walk-in registration, patient directory, and consent workflows, without exposing doctor-only prescription actions or fake dispensing buttons.
- **Audit Logs**: `GET /api/v1/admin/audit-logs` supports Spring `Pageable` (`page`, `size`, `sort`) only. Client-side filtering on the currently loaded page will be clearly labeled as filtering the loaded page.
- **SSE Authentication (`GET /api/v1/events/stream`)**: `SseController` requires `DOCTOR` or `STAFF` role via Spring Security (`Authorization: Bearer <token>`). Because `accessToken` is held in memory in `api-client.js` and native `EventSource` cannot send custom `Authorization` headers, Slice 5 will implement a `fetch()`-based SSE stream reader using the `Authorization` header (never putting JWT tokens in query parameters).
