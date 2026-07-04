# ROADMAP — Timeshtamp

## Vision

Надёжный офлайн-пайплайн: съёмка / импорт / share → original + stamped → Room → галерея → re-stamp только из original. Ошибки некритичных шагов не ломают приложение.

## v1.0 — Стабильный пайплайн (текущий фокус)

- [x] Compensating cleanup в `processSingle` (orphan originals/stamped)
- [x] Save-before-delete в `restamp`
- [x] `LastStampDateTimeStore` — время между сессиями и reboot
- [x] Camera: OEM-agnostic quality + focus
- [x] UI guards: gallery delete, batch abort, camera concurrent capture
- [x] CI (test + debug APK) + Release workflow (tag `v*`)
- [ ] Instrumented тесты MediaStore на API 30/34
- [ ] Orphan cleanup job (файлы без Room-записи)

## v1.1 — UX

- Share activity: progress UI
- Batch: детальный отчёт по каждому файлу
- Gallery: retry при ошибке delete/restamp
- Settings: wire или удалить `syncExifDateTime`

## v1.2 — Качество

- EXIF DateTimeOriginal sync (опционально, offline)
- Stamp preview accuracy vs final capture crop
- ProGuard rules audit для release

## Backlog

- Экспорт настроек штампа
- Виджет быстрого доступа к камере
- Desktop reference parity check
