# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
npm run dev        # Start dev server on port 5173
npm run build      # Production build to dist/
npm run preview    # Preview production build
```

## Architecture

Vue 3 (Composition API, `<script setup>`) + Vue Router 4 + Vite 6 + Axios. Single-page app that mimics Pinterest's marketing/design system — masonry pin grid, cream-neutral chrome, Pinterest Red (#e60023) as the sole accent.

**Entry**: `src/main.js` → creates app, mounts router, imports global CSS.

**Routing** (`src/router/index.js`): All routes use `createWebHistory`. `/` redirects to `/login`. Five view routes: `/login`, `/home`, `/profile`, `/search`, `/favorites`. No route guards — views check `localStorage` for auth.

**Auth**: No tokens. On login, the backend returns a user object which is stored as `currentUser` in localStorage. Components read `JSON.parse(localStorage.getItem("currentUser"))` directly. Logout removes the key and redirects to `/login`.

**API layer** (`src/services/api.js`): Axios instance with `baseURL: http://localhost:8080/api`, 8s timeout. All endpoints are thin exports wrapping axios calls. Image upload uses `multipart/form-data`.

**Image URLs** (`src/utils/imageUrl.js`): Backend returns paths like `/api/images/...` — `resolveImageUrl()` prepends `http://localhost:8080` to make them usable in `<img src>`.

**Design system** (`src/styles.css`): ~900 lines of CSS custom properties and utility classes implementing the Pinterest design spec from `design.md`. All colors, typography, spacing, and rounded corners are CSS variables in `:root`. Component classes (`.btn-primary`, `.pin-card`, `.masonry-grid`, `.modal-card`, etc.) are plain CSS — no CSS-in-JS or scoped styles. Views use these global classes directly.

**Component tree**:
- `App.vue` — root shell: reads user from localStorage, passes to `<PrimaryNav>`, renders `<router-view>`, conditionally shows `<FooterSection>` (hidden on login page)
- `PrimaryNav.vue` — sticky top nav: brand link, Explore link, centered search bar (hidden on login page), user actions (Favorites/Profile/Logout when logged in)
- `PinCard.vue` — masonry tile: image, title, description, tags, favorite button, double-click to preview
- `ImagePreviewModal.vue` — full-image modal with prev/next navigation, favorite/download buttons, metadata sidebar
- `FooterSection.vue` — static 4-column footer

**Key patterns**:
- Infinite scroll: `HomeView` and `SearchView` listen to `window scroll`, load next page when within 180px of bottom
- Favorite toggling: optimistic local state update (+/- count, flip `favorited`), calls API in background
- Image carousel on home page: CSS `transform: translateX` with a cloned-array trick for infinite loop, pauses on hover
- All views manage their own data fetching; no shared store (no Pinia/Vuex)
