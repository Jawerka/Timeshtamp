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
