# Swara Desktop Design Direction

Dial: ENERGY 2 / RHYTHM 2 / MOTION 1

## Identity & Purpose
Swara Desktop is a native Windows music player built with Compose Multiplatform. The interface prioritizes album artwork, dense scannable track rows, and instant playback controls over decorative chrome.

## Palette
- **Dark Ocean (default)**: Base `#0D1524`, Surface `#152033`, Chrome `#09101C`, Ink `#F2F1E8`.
- **AMOLED**: Base `#000000`, Surface `#0D1524`, Chrome `#060910`, Ink `#F2F1E8`.
- **Light Sand**: Base `#F2F1E8`, Surface `#FFFFFF`, Chrome `#E7E5DA`, Ink `#0D1524`.
- **Muted Ink**: Minimum `0.64f` alpha for all readable secondary text and interactive icons so every theme passes WCAG AA (`>= 4.5:1`).
- **Single Accent Rule**: The user-selected accent (`Cobalt`, `Sakura`, `Matcha`, `Tangerine`) is reserved for primary CTAs, active progress/sliders, and active playback indicators. Navigation icons, body text, and headings stay in `Ink`.

## Surfaces, Radii & Glass
- Solid surfaces only; no full-window glassmorphism or backdrop blur.
- Cards and containers use `12.dp`–`14.dp` corners; filter chips use `10.dp`; primary action buttons use `18.dp`; the Floating Dynamic Island uses pill (`999.dp`) collapsed and `22.dp` expanded.

## Typography
- All buttons, chips, sidebar labels, and track rows use `CenteredText` (`LineHeightStyle(Alignment.Center, Trim.Both)`) to compensate for Windows Skia top-leading metrics.

## Motion
- `MOTION 1`: State transitions (`animateColorAsState`, `AnimatedVisibility`) and playback-bound indicators (`AnimatedEqualizerBars`, vinyl rotation when `isPlaying == true`, and loading shimmers while `isLoading == true`). No idle decorative loops.
