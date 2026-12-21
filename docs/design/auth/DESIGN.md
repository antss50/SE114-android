---
name: Local Trust Ecosystem
colors:
  surface: '#f3fbf6'
  surface-dim: '#d3dcd7'
  surface-bright: '#f3fbf6'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#edf6f1'
  surface-container: '#e7f0eb'
  surface-container-high: '#e2eae5'
  surface-container-highest: '#dce4e0'
  on-surface: '#151d1a'
  on-surface-variant: '#43493a'
  inverse-surface: '#2a322f'
  inverse-on-surface: '#eaf3ee'
  outline: '#737969'
  outline-variant: '#c3c9b6'
  surface-tint: '#3c6a04'
  primary: '#3c6a04'
  on-primary: '#ffffff'
  primary-container: '#7db049'
  on-primary-container: '#224000'
  inverse-primary: '#a0d66a'
  secondary: '#8f4e00'
  on-secondary: '#ffffff'
  secondary-container: '#fea047'
  on-secondary-container: '#6d3a00'
  tertiary: '#3a6843'
  on-tertiary: '#ffffff'
  tertiary-container: '#7cad82'
  on-tertiary-container: '#11401f'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#bcf383'
  primary-fixed-dim: '#a0d66a'
  on-primary-fixed: '#0e2000'
  on-primary-fixed-variant: '#2b5000'
  secondary-fixed: '#ffdcc2'
  secondary-fixed-dim: '#ffb77a'
  on-secondary-fixed: '#2e1500'
  on-secondary-fixed-variant: '#6d3a00'
  tertiary-fixed: '#bcefc0'
  tertiary-fixed-dim: '#a0d3a5'
  on-tertiary-fixed: '#00210a'
  on-tertiary-fixed-variant: '#22502d'
  background: '#f3fbf6'
  on-background: '#151d1a'
  surface-variant: '#dce4e0'
typography:
  headline-xl:
    fontFamily: Plus Jakarta Sans
    fontSize: 36px
    fontWeight: '700'
    lineHeight: 44px
    letterSpacing: -0.02em
  headline-xl-mobile:
    fontFamily: Plus Jakarta Sans
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 36px
    letterSpacing: -0.01em
  headline-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 36px
    letterSpacing: -0.01em
  headline-lg-mobile:
    fontFamily: Plus Jakarta Sans
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
    letterSpacing: 0em
  headline-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 26px
    letterSpacing: 0em
  title-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
    letterSpacing: 0em
  title-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 22px
    letterSpacing: 0.005em
  body-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
    letterSpacing: 0.01em
  body-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
    letterSpacing: 0.015em
  body-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
    letterSpacing: 0.02em
  label-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 14px
    fontWeight: '600'
    lineHeight: 20px
    letterSpacing: 0.01em
  label-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
    letterSpacing: 0.03em
  label-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 10px
    fontWeight: '700'
    lineHeight: 14px
    letterSpacing: 0.05em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-mobile: 0.75rem
  margin: 1.5rem
  margin-mobile: 1rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style

This design system expresses neighborhood-first re-commerce built on transparency, safety, and circular sustainability. The target audience encompasses suburban and urban neighbors seeking to buy, borrow, or gift pre-loved household goods, garden tools, and electronics within a tight physical radius. 

The aesthetic is anchored in an organic, Material You-inspired language. Rather than feeling like a sterile transactional classifieds portal, the interface adopts a warm, communal tactile presence. Interfaces should feel welcoming, safe, and conversational—prioritizing clarity of identity, localized safety signals, and unhurried exchange.

Visual pillars:
- **Human & Neighborly:** Ample breathing room, generous touch targets, and rounded physical shapes that lower transactional anxiety.
- **Ecological & Rooted:** Natural foliage and earthy olive accents balanced by a creamy parchment foundation.
- **Explicit Trust Signals:** Prominent placement of reputation tiers, verified neighborhood chips, and clear status tokens throughout every viewport.

## Colors

The palette establishes an organic, sunlit atmosphere that encourages interpersonal trust while adhering to strict legibility criteria.

- **Primary (`#7DB049`):** Fresh olive/leaf green. Used for verified status affirmations, primary call-to-action buttons, active navigation toggles, and positive transaction states.
- **Secondary (`#D9822B`):** Warm amber/apricot. Reserved for seller reputation tiers, trust milestone badges, pending reviews, and prompt tags.
- **Tertiary (`#386641`):** Deep pine green. Applied to high-emphasis status chips, verified neighborhood pill chips, and high-contrast contextual badges.
- **Neutral (`#262E2B`):** Deep charcoal slate with a warm olive undertone. Used for headers, body copy, and primary visual anchors to guarantee AAA readability.
- **Canvas & Surface System:** 
  - Canvas / Scaffold: Warm cream (`#FFF9E4`) providing an approachable, non-sterile backdrop.
  - Surface Default / Cards: Pure clean white (`#FFFFFF`) to make product imagery and verification tiers pop against the cream canvas.
  - Surface Variant: Tinted cream-sage (`#F2F0DB`) for inactive chip containers, subtle dividers, and nested message containers.
  - Functional Danger: Muted brick red (`#BA1A1A`) for safety alerts, blocking, and incident reports.

## Typography

Typography relies on `Plus Jakarta Sans` across all display, body, and UI roles to create a soft, friendly, and approachable reading cadence.

- **Headlines & Titles:** Characterized by tight optical letter spacing and robust medium/bold weights. Headlines avoid imposing corporate severity; curves remain open and legible even at high glance speeds.
- **Body Text:** Ample line-height ensures high legibility for item descriptions, safety protocols, and direct neighborhood chats in sunlight.
- **Labels & Micro-indicators:** `label-sm` and `label-md` employ slight letter spacing expansions to keep verification tokens, trust score numerals, and distance tags crisp when presented within dense chip badges.

## Layout & Spacing

The layout is built for native Android ergonomics, engineered around an 8pt base grid with a 4pt sub-grid for tight micro-alignments.

- **Mobile Viewport Structure:** Uses a single-column or 2-column masonry/feed structure with `margin-mobile` (16px) margins and `gutter-mobile` (12px) gutters. This maximizes screen real estate on handheld devices while avoiding edge cramping.
- **Tablet / Large Form Factor:** Expands into a 4-to-6 column responsive fluid grid with 24px margins, allowing secondary conversational panes or community safety side-drawers to persist alongside feed discovery.
- **Rhythm & Stacking:** 
  - Standard spacing between consecutive input fields or related details uses `space-md` (16px).
  - Groupings of verification badges, seller thumbnails, and titles rely on `space-xs` (4px) and `space-sm` (8px).
  - Distinct sections within product detail views and bottom sheets maintain separation using `space-lg` (24px) or `space-xl` (32px).

## Elevation & Depth

Visual hierarchy leverages soft, sunlit ambient shadowing paired with distinct tonal layering. Cards, bottom sheets, and floating bars never use harsh pitch-black drop shadows; they incorporate natural warm-tinted diffusion that feels integrated with the `#FFF9E4` canvas.

- **Level 0 (Canvas):** `#FFF9E4` base background. Flat, zero elevation.
- **Level 1 (Feed Cards & Surface Items):** Crisp `#FFFFFF` card background with a soft, diffused shadow: `0px 2px 8px rgba(38, 46, 43, 0.05), 0px 1px 2px rgba(38, 46, 43, 0.03)`. Edge definition is preserved against the cream canvas without hard outlines.
- **Level 2 (Interactive Floating Elements, App Bars, Top Location Bar):** `0px 4px 16px rgba(38, 46, 43, 0.08)`. Applied to the sticky top GPS chip bar and contextual floating action filters.
- **Level 3 (Modal Dialogs & Native Bottom Sheets):** `0px 8px 32px rgba(38, 46, 43, 0.12)`. Supported by a warm dimmed backdrop overlay: `rgba(38, 46, 43, 0.40)`.
- **Tonal Contrast Technique:** Low-contrast ghost borders (`1px solid rgba(125, 176, 73, 0.15)`) are occasionally applied to elevated cards to reinforce neighborhood-certified status without adding visual heaviness.

## Shapes

The design system adopts a roundedness index of `2` (0.5rem base unit). Corners communicate warmth and accessibility, reflecting the informal, low-friction nature of local neighborhood interactions.

- **Base Radius (`0.5rem` / `8px`):** Used for micro-badges, checkbox frames, inner image thumbnails, and metadata pill tags.
- **Large Radius (`rounded-lg` / `1rem` / `16px`):** Applied to standard item feed cards, chat bubble clusters, input containers, and prompt modules.
- **Extra Large Radius (`rounded-xl` / `1.5rem` / `24px`):** Reserved for bottom sheet sheet-tops, category feature carousels, and dialog panels.
- **Full Pill Radius (`9999px`):** Applied consistently to actionable buttons, top-app-bar GPS chips, verification status capsules, and active bottom navigation indicator pills.

## Components

### Top App Bar & GPS Area Pill Chip
- The Top App Bar rests on the cream background or floats at Elevation 2 with a semi-translucent backdrop filter.
- Anchored in the center or leading position is the **GPS Area Pill Chip**: container background `#F2F0DB`, border `1px solid rgba(125, 176, 73, 0.3)`, full pill radius. 
- Contains a live status dot (`#7DB049` for Verified Location, animated soft pulse), text `Downtown • Verified 🟢` in `label-md` bold, followed by a subtle chevron down icon for neighborhood radius adjustment.

### Bottom Navigation Bar (Android M3 Inspired)
- Fixed at the bottom edge using crisp `#FFFFFF` with Elevation 2 and an upper border `1px solid rgba(38, 46, 43, 0.06)`.
- Features 4 or 5 primary tabs (Explore, Neighborhood Feed, Messages, My Listings, Profile).
- The active state encloses the icon inside a pill-shaped indicator container colored with soft primary tone `rgba(125, 176, 73, 0.18)` and an icon/label filled with `#386641`.

### Trust Score Badges & Verification Banners
- **Trust Score Badge:** Pill-shaped badge featuring an amber star/shield icon, secondary background `rgba(217, 130, 43, 0.12)`, text `#D9822B` set in `label-sm`. Displays scores (e.g., `4.9 ★ (48 swaps)`).
- **Verification Status Banner:** Embedded at the head of listings or profile sheets. Pure white background, bounded by a 1.5px border of `#7DB049`. Features a leaf/check icon with copy: "Neighbor Identity & Address Verified" in `label-md` (`#386641`).

### Item Cards
- Surface `#FFFFFF`, rounded corners `1rem` (16px), Elevation 1.
- Image ratio `4:3` or `1:1` with a subtle inner border and rounded top edges.
- Floating overlay over the image: a bottom-left distance chip (e.g., "0.4 mi away", full pill, semi-transparent dark charcoal with white text) and a bottom-right verification leaf icon.
- Content body: Item title in `title-md`, price / swap label in bold `#262E2B`, seller mini-avatar alongside the neighborhood trust score badge in `space-sm` gap.

### Buttons
- **Primary:** Full pill radius (`9999px`), background `#7DB049`, label in `#FFFFFF` (`label-lg`). Pressed state dims to `#6B983E`.
- **Secondary / Tonal:** Full pill, background `rgba(125, 176, 73, 0.12)`, text `#386641`.
- **Outlined / Neighbor Chat:** Border `1.5px solid #7DB049`, text `#386641`, transparent background.

### Input Fields & Search Bars
- Search bar: Full pill container, `#FFFFFF` fill, Elevation 1, icon `#7DB049`, placeholder in `#262E2B` with 50% opacity.
- Form inputs: Rounded `0.75rem` (12px), background `#FFFFFF`, border `1px solid rgba(38, 46, 43, 0.15)`. Focused state transitions to `2px solid #7DB049` with no offset outline.

### Chat Bubbles & Meetup Coordination
- **Incoming Bubble:** Background `#FFFFFF`, rounded corners `16px` with bottom-left corner tightened to `4px`. Crisp drop shadow.
- **Outgoing Bubble:** Background `#7DB049`, text `#FFFFFF`, rounded corners `16px` with bottom-right corner tightened to `4px`.
- **Safe Exchange Suggestion Box:** Dedicated inline component inside chat proposing "Verified Public Swap Spots" (e.g., local library, police station parking lot), styled with background `#F2F0DB` and border `1px dashed #7DB049`.

### Review & Rating Dialogs
- Modal container with `rounded-xl` (24px) corners, white card surface, Elevation 3.
- Interactive star/leaf rating selectors in `#D9822B`.
- Multi-select endorsement chips: "Punctual", "Accurate Description", "Kind Neighbor", "Eco Friendly", using default chip states that toggle into solid `#7DB049` filled chips.