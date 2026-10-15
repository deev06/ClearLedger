# Design System — ClearLedger

## Art direction

**Calm, editorial fintech:** an understated professional operations workspace with the warmth of an editorial publication and the precision of a financial tool. Beautiful through typography, alignment, spacing, and micro-interactions—not through decoration density.

The UI should not resemble a generic generated dashboard, crypto exchange, or AI landing page. The application dashboard is the product; no giant hero section or fake marketing metrics.

## Color tokens

Use CSS variables and semantic tokens rather than sprinkling hex values through components. Start with these approximate light theme values; tune for AA contrast as needed.

| Token | Suggested value | Use |
|---|---|---|
| `--background` | `#F7F6F2` | warm ivory app canvas |
| `--surface` | `#FFFFFF` | main table and dialog surfaces |
| `--surface-subtle` | `#F0F0EA` | understated groups and inset panels |
| `--foreground` | `#222824` | primary text, nearly-black green ink |
| `--muted-foreground` | `#737B75` | secondary copy and metadata |
| `--border` | `#E2E4DC` | fine dividers and input outlines |
| `--sage` | `#DDEBE0` | soft positive/neutral accent |
| `--sage-ink` | `#285742` | sage accent text/icons |
| `--powder-blue` | `#E2ECF6` | information accent |
| `--lavender` | `#EAE4F4` | secondary selection accent |
| `--peach` | `#F7E6D9` | warm highlight, sparingly |
| `--success` | `#2D6A4F` | successful state with text/icon |
| `--warning` | `#8A5A14` | needs-attention state |
| `--danger` | `#A23B3B` | errors and destructive actions |

Keep status meaning consistent. Pastels are surfaces, not a reason to use low-contrast text. Use appropriate dark foreground colors on light accent backgrounds. Do not encode state by color alone; add labels and icons.

## Typography

- **UI and body:** Geist Sans; fallback `Inter`, system UI. Use 14–16px body copy, 12–13px for dense table metadata, and comfortable line-height.
- **Numbers, business IDs, timestamps, compact technical labels:** IBM Plex Mono. Enable tabular numerals. Align amounts right.
- **Editorial accent only:** Fraunces for the small wordmark or one restrained welcome/title moment, never for dense tables, forms, or long copy.
- Download via package/CSS import only if the dependency is suitable; otherwise use reliable system fallbacks. Avoid loading many font weights.

## Layout

- Desktop: slim navigation rail/sidebar around 220–240px; content area has a clear page title, 1-line helper text, primary action, then data-oriented sections.
- App canvas around 1440px should feel airy but not sparse. Content max-width may expand for tables.
- Use a consistent spacing scale (4, 8, 12, 16, 20, 24, 32, 40, 48px).
- Border radius: 8–12px for controls and surfaces; reserve 14–16px for major sections. Don't wrap everything in individual cards.
- Prefer 1px borders and gentle surface contrast over heavy shadows. Shadows are limited to popovers/dialogs.
- Use icons from `lucide-react`; no emoji for interface iconography.

## Core screen design

### Global shell

- Compact sidebar/navigation: ClearLedger wordmark, Overview, Reconciliation, Exceptions, Imports. Current item has a soft sage/lilac surface and a strong text contrast.
- Top bar: breadcrumb/page title or context, compact status indicator for API/database if available, and a primary action relevant to the page.
- Use realistic sample data only after it is loaded from the app's seeded CSV or API.

### Overview

- Lead with one clear heading such as “Operations overview” and subtle supporting context.
- KPI row: Total records processed, Matched, Exceptions open, and Latest run status. KPIs must be calculated from API data, with tooltips or time range if useful.
- Under it: a simple 7/14-day trend only if dates exist and data supports it; otherwise show an honest recent-runs table and exception queue.
- Use different pastel tones to group meaning, not one accent color for every card.

### Reconciliation

- Table first: run ID, source batches, started, matched, exceptions, status.
- Detail page uses clear field-level before/after values and a compact summary. Use row highlighting only where it helps reveal a discrepancy.

### Exceptions

- Filters for status, discrepancy type, date, and search if those filters are implemented.
- Status and severity badges need legible text; amount/date comparisons align consistently.
- Details view contains record comparisons, resolution notes, state transition, and chronological audit trail.

### Imports

- Drop zone that is visually quiet and clearly labels the accepted format.
- Source selection for “Counterparty” and “Internal ledger.” Show selected filename, size, progress if real, accepted/rejected row counts, and downloadable row errors only if implemented.
- Don't auto-start a run without user intent; clearly distinguish import from reconciliation.

## Component rules

Use shadcn/ui primitives with customized theme tokens. Prefer: Button, Card, Badge, Dialog, Sheet, Tooltip, Tabs, Table/Data Table, Skeleton, Alert, Input, Select, Dropdown Menu, Separator, Progress only for actual progress, and Sonner toasts.

Create reusable primitives when they standardize visual behavior: `PageHeader`, `KpiCard`, `StatusBadge`, `EmptyState`, `ErrorState`, `DataTableToolbar`, `MonospaceValue`, `FieldDiff`, `ConfirmDialog`.

Avoid massive universal components with 20 props. Keep table columns explicit and readable.

## Motion guidelines

Use Motion for React (`motion/react`, formerly Framer Motion). Favor 140–240ms micro-interactions and subtle spring transitions. Examples:

- First load: a single short fade/translate with modest stagger across key sections.
- Table filters: subtle layout transition, not a whole-table theatrical animation.
- Dialogs/sheets: opacity + small scale/translate, with correct focus handling.
- Buttons: small press response; do not scale layout-heavy content.
- New result counts: animate only when a real API response changes them.
- React Bits: at most one subtle decorative implementation in an empty state or onboarding accent, and only after checking bundle size/accessibility. Do not use distracting text distortions or WebGL for operational tables.
- Honor `prefers-reduced-motion`; disable or substantially reduce non-essential motion.

## Responsive and accessible behavior

- Test laptop/desktop and mobile widths. Sidebar becomes a sheet or compact navigation on smaller screens.
- Tables keep readable columns with horizontal scroll or a purposeful mobile summary; do not crush columns into unreadable text.
- Inputs have visible labels and described validation errors. Buttons have meaningful accessible names.
- Keyboard navigation and focus rings always work. Color contrast must remain readable. Avoid hover-only access to information.

## Explicit anti-patterns

No full-page gradient mesh, omnipresent glassmorphism, neon glows, blurred blob backgrounds, giant gradient text, fake terminal panels, useless skeleton loaders that never resolve, random donut charts, percentage rings with no defined denominator, stock images on the dashboard, excessive rounded pills, decorative cursor trails, emoji-only statuses, or lorem ipsum in final states.
