# Audit — Timeshtamp

Дата аудита: 2026-07-04

## Цель

Максимально надёжный **основной пайплайн** (съёмка / импорт / share → original → stamp → stamped → Room). Вторичные экраны — с graceful degradation, без падений на некритичных ошибках.

## Оценка пайплайна

| Компонент | Статус | Комментарий |
|-----------|--------|-------------|
| `processSingle` | Улучшено | Compensating delete при decode/Room failure |
| `restamp` | Хорошо | Save-before-delete, rollback new stamped on Room fail |
| `processBatch` | Хорошо | Per-item errors, abort при 0 или >99 файлов |
| `deletePhoto` | Приемлемо | Best-effort file delete; Room всегда удаляется |
| `regenerateAllStamps` | Хорошо | Продолжает при ошибках отдельных фото |
| Share intent | Базово | Toast on error; нет progress UI |
| Camera capture | Улучшено | Atomic guard от двойного capture |

## Инварианты (соблюдаются)

1. Re-stamp читает только `originalContentUri`
2. Originals всегда с `.nomedia`
3. Batch не останавливается на ошибке одного файла
4. `ProcessingError` → понятные сообщения в UI
5. Нет сетевых разрешений

## Исправлено в этом аудите

- Orphan originals при decode failure — cleanup
- Orphan stamped + original при Room save failure — cleanup
- Декод из уже прочитанных `originalBytes` (без повторного read URI)
- Gallery delete: `isProcessing`, try/catch, partial batch delete report
- Gallery restamp: валидация даты
- Camera: атомарный guard concurrent capture
- Batch UI: отображение `aborted` + `abortReason`
- Удалён мёртвый код: `PreviewCoordinateMapper`, `decodeBitmap`, `copyToAppStorage`
- Тесты: cleanup paths, ProcessingError, concurrent capture, batch limit

## Оставшиеся риски

| Риск | Приоритет | План |
|------|-----------|------|
| Orphan files при kill процесса mid-pipeline | P2 | Cleanup job при старте |
| `deletePhoto`: файлы не удалились, Room удалён | P2 | Лог + optional retry |
| Share без persistable permission | P2 | Явное сообщение пользователю |
| `syncExifDateTime` не реализован | P3 | Wire или remove setting |
| Stock camera HDR vs CameraX quality | P3 | Документировать ограничение |

## Покрытие тестами

### Покрыто

- `PhotoProcessingServiceTest` — happy path, no source, restamp order, batch continue, cleanup, batch abort
- `PhotoDaoTest`, `NomediaPolicyTest`, `BitmapUtilsTest`
- `ProcessingErrorTest`, `TimeAdvanceTest`, `BatchValidatorTest`
- `CameraViewModelTest`, `GalleryViewModelTest`, `BatchViewModelTest`
- `CameraDeviceSupportTest`, `CameraStampMapperTest`
- `ShareIntentParserTest`, `ProjectLayoutTest`

### Рекомендуется добавить

- `MediaStoreStorageTest` (Robolectric shadow)
- Instrumented E2E: capture → gallery → restamp
- `SettingsViewModel` regenerate cancel path

## Рекомендации по развитию

1. **Пайплайн first** — любые фичи через `PhotoProcessingService`, не в обход
2. **Result everywhere** — сервисы возвращают `Result`, UI показывает `userMessage()`
3. **Тест на каждый инвариант** — особенно cleanup и restamp order
4. **CI обязателен** — `test` + `assembleDebug` на каждый PR
5. **Release** — только через tag `v*` после green CI
