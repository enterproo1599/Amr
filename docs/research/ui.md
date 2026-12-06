# UI Research & Design Brief — "Desert Road at Dawn" (`الريف المصرى`)

## Field Ergonomics & Environmental Constraints
- **Primary Device Baseline:** Samsung Galaxy Tab A7 (`SM-T505` / `SM-T505N`, Snapdragon 665, 3 GB RAM, Android API 24+) and compact Android phones (`360x640`, `412x915`).
- **Environment:** Direct Western Desert sunlight (Minya), dusty/gloved fingers, mixed offline/2G connectivity, Arabic RTL engineers paired with LTR stationing (`0+040`), road codes (`MR1`, `SR2`), and phone numbers (`01032258579`).

## Three-Theme Color Matrix
| Token | Night Mode | Day Mode (Warm Paper) | Sunlight High-Contrast |
| :--- | :--- | :--- | :--- |
| `background` | `#0B1220` | `#FAF7F0` | `#FFFFFF` |
| `surface` | `#121B2E` | `#FFFFFF` | `#FFFFFF` |
| `surfaceVariant` | `#1A263E` | `#EFECE3` | `#F1F5F9` |
| `primary` | `#E3B04B` (Amber Gold) | `#9A6300` (Dark Gold `>=4.5:1`) | `#003399` (Deep Cobalt `>=9:1`) |
| `secondary` | `#2FC7B8` (Oasis Teal) | `#0B6E63` (Deep Teal `>=4.5:1`) | `#000000` |
| `onSurface` | `#EAF0FA` | `#0F172A` (Ink Navy) | `#000000` |
| `outline` | `#334155` | `#CBD5E1` | `#000000` (`2dp` solid borders, 0 alpha) |

## Typography & BIDI Policy
- **Headings & Numeric KPIs:** `CairoFontFamily` with `fontFeatureSettings = "tnum"`.
- **Body Copy:** `IbmPlexArabicFontFamily` (`lineHeight >= 1.4x fontSize`).
- **Creator Credit Calligraphy:** `ArefRuqaaFontFamily` (`app/src/main/res/font/aref_ruqaa.ttf`) strictly reserved for `"إنشاء م/ عمرو حسين عيسى"` / creator signature accents.
- **LTR Isolate:** Always wrap stationing, percentages, emails, and phones in `\u2066...\u2069` via `StationUtils.bidiIsolate(...)`.
- **Accessibility:** Minimum `48.dp x 48.dp` touch targets; tested cleanly up to `200%` font scale (`LocalDensity.fontScale = 2f`).
