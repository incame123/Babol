---
name: "Bubble Shooter - Classic Casual Game UI"
description: "A cheerful, tactile, deep-navy 2D casual puzzle game design system with glossy bubble surfaces, rounded capsule controls, and high-contrast arcade HUD elements."
---

## Overview

Bubble Shooter is a classic 2D casual puzzle game built for Android portrait phones (360×800 dp reference). The visual language blends the immediate familiarity of classic bubble-shooter arcades with a crisp, modern, tactile game-native UI. Every surface feels like a physical game piece—rounded, dimensional, softly highlighted from above, and grounded in a deep midnight-navy game world.

**Do's and Don'ts:**
- **Do** use deep navy and rich indigo game panels with soft inner top highlights and bottom drop shadows so controls feel pressable and tactile.
- **Do** keep bubble colors vivid and distinct (`bubble-red`, `bubble-blue`, `bubble-yellow`, `bubble-green`, `bubble-purple`, `bubble-orange`) with subtle glossy highlights and distinct inner icon/shape cues for color-vision accessibility.
- **Do** keep HUD elements compact, rounded, and high-contrast so the bubble board always commands the screen.
- **Don't** use white paper-like panels, flat rectangular cards with thin grey borders, notebook/clipboard styling, or spreadsheet-like lists.
- **Don't** use futuristic sci-fi neon wireframes, casino chrome, or backdrop-blur glassmorphism that obscures gameplay.

## Colors

The palette anchors the game in a rich **Midnight Navy** atmosphere (`background: #0D1536`, `surface: #141E4A`), allowing vivid **Aqua Sky** primary actions (`#00B8E6`), **Warm Gold** rewards (`#FFC82C`), and the six classic **Bubble Colors** to pop with effortless clarity.

```yaml
colors:
  primary: "#00B8E6"
  on-primary: "#001F28"
  primary-container: "#00D2FF"
  on-primary-container: "#002B38"
  secondary: "#2A3E84"
  on-secondary: "#F0F6FF"
  secondary-container: "#1E2D66"
  on-secondary-container: "#D6E4FF"
  accent: "#FFC82C"
  on-accent: "#291800"
  success: "#22D86A"
  on-success: "#042912"
  warning: "#FF9124"
  on-warning: "#2B1200"
  error: "#E02847"
  on-error: "#FFFFFF"
  background: "#0D1536"
  on-background: "#F4F8FF"
  surface: "#141E4A"
  surface-container-low: "#10193D"
  surface-container: "#1B285E"
  surface-container-high: "#243575"
  surface-container-highest: "#2F438F"
  on-surface: "#F4F8FF"
  on-surface-variant: "#B4C4EC"
  outline: "#7A8EC2"
  outline-variant: "#364A8C"
  scrim: "#060A1F"
  bubble-red: "#FF3D5A"
  bubble-blue: "#1DA1FF"
  bubble-yellow: "#FFD21E"
  bubble-green: "#22D86A"
  bubble-purple: "#A84DFF"
  bubble-orange: "#FF8A1F"
```

## Typography

Friendly, rounded geometric sans-serif typography (**Fredoka**) delivers warm arcade personality and effortless legibility at small mobile sizes. **Cousine** is reserved for tabular debug/version tags if needed. All numeric counters (scores, coins, remaining shots, level numbers) use `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Fredoka"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Fredoka"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Fredoka"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: 0px
  headline-lg-mobile:
    fontFamily: "Fredoka"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: 0px
  headline-md:
    fontFamily: "Fredoka"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Fredoka"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Fredoka"
    fontSize: 15px
    fontWeight: 500
    lineHeight: 22px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Fredoka"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.25px
  label-md:
    fontFamily: "Fredoka"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.25px
  label-sm:
    fontFamily: "Fredoka"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.3px
```

## Layout & Spacing

Designed for a **360×800 dp Android portrait** viewport with safe-area padding at top (status bar) and bottom (gesture/navigation bar or reserved banner ad slot). A strict 4px/8px spacing rhythm keeps HUD capsules, level tiles, and popup actions aligned without crowding the playable bubble board.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

Depth is achieved through **tonal layering** (`background` → `surface` → `surface-container` → `surface-container-high`) paired with **tactile 3D-lite edge treatments**: a crisp 1px–2px top inner highlight (`rgba(255,255,255,0.22)`), a solid darker bottom lip (`3px–4px` border-b) on pressable buttons, and soft ambient navy shadows underneath floating popups. Never use flat hairline grey borders or heavy black drop shadows.

## Shapes

Every interactive element uses generous, friendly rounding. Buttons and HUD counters are full capsules (`full`), floating game popups use `xl` (`24px`), and collectible reward tiles or level pieces use `lg` (`16px`) or `full` circles.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 20px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel snappy and bouncy like a physical toy. Button presses scale down (`scale-95`) within `80ms`, popups enter with a quick spring-like deceleration, and bubble/star reveals animate `transform` and `opacity` only.

```yaml
motion:
  press:
    duration: 80ms
    delay: 0ms
    timingFunction: ease-out
  popup-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0.9, 0.3, 1.1)
  popup-exit:
    duration: 140ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Cheerful, encouraging, and concise. Celebrations are warm (`LEVEL COMPLETE!`), failures are supportive (`TRY AGAIN`, never harsh or shaming).
- **Capitalisation:** Title Case or ALL CAPS for short arcade headers and primary buttons (`PLAY`, `NEXT LEVEL`, `PAUSED`); Sentence case for short helper messages (`Out of shots! Watch a short video for 5 extra shots.`).
- **Labels:** Action-oriented and short (1–3 words) so buttons never wrap on 360dp phones.
- **Numbers:** Always `tabular-nums`; commas for thousands (`12,450`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Modal** → `@components/modal.html` — `modal-standard`, `modal-alert`, `modal-drawer`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
