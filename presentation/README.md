# EcoPulse — 3D Defense Presentation

A separate Vite + React + TypeScript + @react-three/fiber app. Nothing in `src/` or `gui-3d/` is used or changed.

## Start

```bash
cd presentation
npm install      # first time only
npm run dev      # opens http://127.0.0.1:5180
```

## Controls

| Key | Action |
|---|---|
| → · Space · PageDown | next slide |
| ← · Backspace · PageUp | previous slide |
| Home / End | first / last slide |
| F | full screen |

## Before the defense

- Fill in the course, semester and professor name in `src/config.ts`.
- Put the Arab Academy logo at `public/aast-logo.png`. Until then a placeholder circle is shown.
- For slide 13, start the EcoPulse 3D app with `run-3d.bat`. It runs on port 5173, and this deck runs on 5180, so the two never clash.
- Speaker notes are in `SPEAKER_NOTES.md`.
