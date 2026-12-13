# Passage AI · Design system

This file is how the interface stays consistent. Any new page, component or
feature in `view/` follows it. The visual rules come from `SKILL.md` at the
repository root; this file maps those rules onto the concrete tokens and
classes in this codebase.

If something here blocks you, change this file in the same pull request rather
than inventing a one off style.

---

## 1. The one rule

**Do not write loose visual values.** Every colour, size, weight, radius,
shadow and transition resolves to a token or a named class defined in
`src/index.css`. A component that hard codes `text-[17px]`, `#6b7280` or a
custom cubic bezier is a bug.

---

## 2. Typeface

One family: **Manrope**, self hosted through `@fontsource-variable/manrope`
(imported once in `src/main.tsx`). Never introduce a second font. Numerals may
use `tabular-nums`; mono is only allowed for code.

- No italics (the CSS neutralises `em` and `i`).
- No black / 900 weights. Semibold is the maximum.
- Headings use `text-wrap: balance`, body copy uses `text-wrap: pretty`
  (set globally on `body`, remembered per heading with `text-balance`).
- No hyphens inside sentences. Rewrite the phrase.

---

## 3. Text styles

Use the class, never the raw utilities. Defined in `src/index.css`.

| Class | Size / line | Weight | Use |
|---|---|---|---|
| `heading-1` | 36 / 48 / 60 | Semibold | Landing hero only (steps up at `sm` and `lg`) |
| `heading-2` | 48 / 48 | Semibold | Large marketing statement |
| `heading-3` | 30 / 36 (steps to 36 / 40 at `sm`) | Semibold | Tagline reveal, big page title |
| `heading-4` | 30 / 36 | Semibold | Page title (`h1` on app pages) |
| `heading-5` | 24 / 32 | Semibold | Auth card title, hero number |
| `heading-6` | 20 / 28 | Semibold | Section heading, logo wordmark |
| `title-1` | 20 / 28 | Medium | Card title, list item title |
| `title-2` | 18 / 28 | Medium | Sub section |
| `title-3` | 16 / 24 | Medium | Small card title, step label |
| `title-4` | 14 / 20 | Medium | Form label, label that leads a block |
| `title-5` | 12 / 16 | Medium | Tiny label |
| `body-1` | 16 / 24 | Semibold | Strong body, list row title |
| `body-2` | 16 / 24 | Medium | Body |
| `body-3` | 16 / 24 | Regular | Default paragraph |
| `body-4` | 14 / 20 | Semibold | Small strong body |
| `body-5` | 14 / 20 | Medium | Small body, control text |
| `body-6` | 14 / 20 | Regular | Small body, card description |
| `caption-1` | 14 / 20 | Medium | Metadata |
| `caption-2` | 14 / 20 | Regular | Helper text, card description |
| `caption-3` | 12 / 16 | Semibold | Eyebrow, badge |
| `caption-4` | 12 / 16 | Medium | Tiny metadata |
| `caption-5` | 12 / 16 | Regular | Fine print |

Buttons use the `Button` component, which already carries its own text size per
`size`. Do not set font size on a button.

---

## 4. Colour

Defined as CSS variables in `:root` (light) and `.dark`, exposed through
`@theme` so they work as normal Tailwind colours.

| Token | Use |
|---|---|
| `background` | Page background, warm paper |
| `foreground` | Primary text, deep indigo ink |
| `card` | Card and input surfaces |
| `muted` / `muted-foreground` | Quiet fills, secondary text |
| `primary` / `primary-foreground` | Brand colour, primary buttons |
| `brand-50` … `brand-700` | Tints, icon tiles, hover states |
| `sand-50` … `sand-200` | Warm neutral blocks, form panels |
| `accent` | Selected nav, soft highlight |
| `success` / `success-soft` | Confirmations, current status |
| `destructive` | Errors and destructive actions |
| `border` / `input` / `ring` | Lines, control borders, focus |

Rules:

- Backgrounds are flat. **No gradients** anywhere except the hero heading text
  (`.text-gradient-hero`), which is the one approved exception.
- Dark mode only uses `#181818`, `#1F1F1F`, `#272727`, `#313131`.
- Never put a border on one side of a card. All sides or none.

---

## 5. Spacing

Only these steps. In Tailwind: `0`, `0.5`, `1`, `2`, `3`, `4`, `6`, `8`, `10`,
`12`, `16`, `20`, `24`.

| Token | px | Tailwind |
|---|---|---|
| Spacing 0 | 0 | `0` |
| Spacing 25 | 2 | `0.5` |
| Spacing 50 | 4 | `1` |
| Spacing 75 | 8 | `2` |
| Spacing 100 | 12 | `3` |
| Spacing 200 | 16 | `4` |
| Spacing 300 | 24 | `6` |
| Spacing 400 | 32 | `8` |
| Spacing 500 | 40 | `10` |
| Spacing 600 | 48 | `12` |
| Spacing 700 | 64 | `16` |
| Spacing 800 | 80 | `20` |
| Spacing 900 | 96 | `24` |

Main buttons: 8px vertical, 12px horizontal padding (the `Button` default size).

---

## 6. Radius

Base `--radius` is 12px. Use `rounded-lg` for controls, `rounded-xl` for cards,
`rounded-2xl` for large panels.

Nested shapes follow the formula `inner = outer − gap` when the gap is under
32px and the result is above 2px. Example: a `rounded-xl` card with 16px of
padding uses `rounded-lg` inside.

---

## 7. Motion

One curve: `ease-brand` → `cubic-bezier(0.22, 1, 0.36, 1)`.

- Layout and position changes: `duration-500`.
- Colour and opacity: `duration-300`, never under 200ms.
- Animate `transform` and `opacity` only, never width, height or top.
- `prefers-reduced-motion` is handled globally in `index.css`; do not add
  animation without checking it there.
- Scroll reveals use the `Reveal` component or `useScrollReveal`, never a raw
  scroll listener.

---

## 8. Icons

`@phosphor-icons/react` only. Import the `…Icon` export:

```tsx
import { GraduationCapIcon } from '@phosphor-icons/react'
```

- Default weight for inline UI: regular. Use `weight="duotone"` inside icon
  tiles and feature blocks.
- Sizes: `size-4` inline with text, `size-5` in list rows, `size-6` in a 40px
  tile.
- Sprite icons in `public/icons.svg` are unused; do not add new sprite icons.

---

## 9. States

Every interactive element ships all of these. `Button`, `Input`, `Select` and
`Textarea` already do.

- **Hover** — background, border or a small rotate.
- **Active** — `active:scale-[0.98]` on buttons.
- **Focus** — visible ring. Never remove it.
- **Loading** — `Skeleton` shaped like the real content. A spinner is only
  acceptable inside a button that is submitting.
- **Empty** — `EmptyState`, with an explanation and the next action.
- **Error** — inline `Alert variant="destructive"` with a specific sentence and
  a way forward. Never `window.alert`.

Every list that can grow needs an empty state. Every page needs a loading and an
error state.

---

## 10. Components

Reuse these instead of building a new one.

| Component | Path | Notes |
|---|---|---|
| `Button` | `ui/button.tsx` | `default`, `outline`, `secondary`, `ghost`, `destructive`, `link`; sizes `sm`, `default`, `lg`, `icon`, `icon-sm` |
| `Card*` | `ui/card.tsx` | `Card`, `CardHeader`, `CardTitle`, `CardDescription`, `CardContent`, `CardFooter` |
| `Input`, `Select`, `Textarea` | `ui/*` | Shared focus and invalid treatment |
| `Label` | `ui/label.tsx` | Title 4 typography |
| `FormField` | `ui/form-field.tsx` | Label + control + error |
| `Alert` | `ui/alert.tsx` | `default`, `success`, `destructive`; icon included |
| `Badge` | `ui/badge.tsx` | `brand`, `neutral`, `success`, `warning` |
| `Progress` | `ui/progress.tsx` | `value` 0 to 100 |
| `Skeleton` | `ui/skeleton.tsx` | Shape it like the content |
| `EmptyState` | `ui/empty-state.tsx` | Icon, title, description, action |
| `Logo`, `PassageMark` | `brand/*` | Brand lockup and mark |
| `AppHeader` | `layout/AppHeader.tsx` | Signed in top bar: menu trigger, logo, core links, reminder bell, account |
| `AppSidebar` | `layout/AppSidebar.tsx` | Slide-over drawer with every destination; opened by `AppHeader` |
| `SiteHeader`, `SiteFooter` | `marketing/*` | Public pages |
| `Reveal`, `TaglineReveal` | `marketing/*` | Scroll motion |

### App shell

Signed in pages use one shell, `AppHeader` plus `AppSidebar`.

- The **top bar** holds only the essentials: the menu trigger, the logo, four
  core links (Applications, Documents, Universities, Scholarships), the
  reminder bell, the avatar link to the profile, and log out. Everything else
  belongs in the drawer.
- The **drawer** opens over the page from the left and groups destinations into
  Workspace, Explore and Account (Admin replaces Workspace for an admin). It
  closes on Escape, on the backdrop, on the trigger and on picking a link.
- On a phone the top bar keeps the trigger, logo, bell and avatar, and drops the
  core links and the log out button. The drawer carries them instead.
- The drawer uses `drawer-panel` and `drawer-backdrop` from `index.css`; do not
  add a second slide animation.

---

## 11. Page recipes

**App page** (`ProfilePage`, `DashboardPage`)

```
<main class="bg-background min-h-svh">
  <AppHeader />
  <section class="mx-auto max-w-6xl px-4 py-10 sm:px-6">
    <header class="max-w-[680px] space-y-2">
      <p class="caption-3 text-brand-600">Eyebrow</p>
      <h1 class="heading-4">Page title</h1>
      <p class="body-3 text-muted-foreground">One sentence.</p>
    </header>
    ...
  </section>
</main>
```

**Marketing section**: `Reveal` wrapper, `caption-3` eyebrow, `heading-4` title,
`body-3 text-muted-foreground` intro capped at 680px.

**Marketing hero**: a centered column (`mx-auto flex max-w-4xl flex-col
items-center text-center`): badge, `heading-1`, intro at `max-w-2xl`, buttons,
then the product mock below with `mt-16`. The headline must read in two or three
lines at 1280px; check the wrap before shipping.

**Form**: `Card` → `CardHeader` with an icon tile and title → `CardContent` →
`form` with `space-y-6`, a `grid gap-5 sm:grid-cols-2`, a `hairline`, then a
right aligned submit button.

---

## 12. Accessibility and ship checks

- Semantic HTML: one `main`, real `nav`, `header`, `footer`, `section`.
- Every icon that carries meaning has a label; decorative icons get `aria-hidden`.
- Icon only buttons need `aria-label`.
- Keyboard focus is always visible.
- Check at 390px: no horizontal scroll, buttons keep their text inside, the
  primary action is visible without zooming.
- Every page can be left: a link back, or the shared header.
- Page `<title>` and meta live in `index.html`; update them when the product
  changes.

---

## 13. Adding something new

1. Check the table in section 3 and 10. If it exists, use it.
2. If you need a new text style, add the next number in its group (for example
   `body-7`) built from a scale step. Do not invent a name.
3. If you need a new colour, add it to `:root` and `.dark`, expose it in
   `@theme`, then use the token.
4. Add the component to section 10 when you add it to `ui/`.
5. Run `npm run build`. Optionally check the page at 390px and 1280px.
