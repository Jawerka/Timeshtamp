# Architecture — Timeshtamp

## Модули

| Модуль | Ответственность |
|--------|-----------------|
| `app` | Application, навигация, Share activity, онбординг |
| `core:domain` | Модели, формат времени, валидация, сдвиг времени |
| `core:stamp` | `StampRenderer`, EXIF/Bitmap utils |
| `core:storage` | MediaStore, Room, DataStore, `PhotoProcessingService` |
| `feature:camera` | CameraX, оверлей, wheel pickers |
| `feature:gallery` | Сетка, детальный экран, re-stamp |
| `feature:batch` | Пакетный импорт |
| `feature:settings` | Настройки смещения и `.nomedia` |

## Пайплайн

1. Сохранить оригинал в `DCIM/Timeshtamp/originals/`
2. `StampRenderer.render()` → `DCIM/Timeshtamp/stamped/`
3. Запись `PhotoEntity` в Room
4. Re-stamp читает original URI, перезаписывает stamped

## Offline

В манифесте нет `INTERNET`. Все операции локальные.

## Обработка ошибок

`PhotoProcessingService` возвращает `Result<PhotoRecord>`. Ошибки — sealed `ProcessingError` в `core:domain` с `userMessage()` для UI. Re-stamp: save-before-delete (старый stamped удаляется только после успешного save + Room update).

## Originals visibility

`.nomedia` на `originals/` применяется **всегда** (`ensureOriginalsHidden`). Опционально — root `.nomedia` при «Скрыть всю папку».
