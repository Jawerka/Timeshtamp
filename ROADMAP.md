# ROADMAP — Timeshtamp

## Vision

Офлайн-приложение с надёжным пайплайном: съёмка / импорт / share → original + stamped → Room → in-app галерея → re-stamp только из original.

## v0.1 (базовый релиз)

- CameraX, wheel pickers, batch import, share intent
- MediaStore `DCIM/Timeshtamp/`, Room, in-app gallery
- Stamp settings, regenerate all

## v0.2 — Надёжность (текущий фокус)

- Save-before-delete в `restamp`
- `ProcessingError` / `Result` в `PhotoProcessingService`
- Originals **всегда** скрыты (`.nomedia`), toggle убран
- Bitmap downsample (max 4096 px)
- UI busy guards (gallery, batch)
- Расширенные unit-тесты pipeline

## v0.3 — UX

- Тёмная тема (SYSTEM / LIGHT / DARK)
- UI polish (`TimeshtampColors`, dimens)
- Batch: список ошибок
- Share: persistable URI + user messages

## v0.3.1 — Камера

- Flash cycle OFF → AUTO → ON (короткое нажатие)
- Torch (долгое нажатие)
- Tap-to-focus + индикатор

## v0.4 — Качество

- Orphan cleanup job (originals без Room)
- Wire или удалить `syncExifDateTime`
- Instrumented tests MediaStore / stamp pixels

## Backlog

- Widgets, shortcuts, export bundle
- Dynamic Material You (Monet)

## Non-goals

- Интернет, облако, аналитика, crash-репортеры
- «Коммерческая безопасность» (шифрование vault, лицензии)
