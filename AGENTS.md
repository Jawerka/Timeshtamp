# AGENTS.md — Timeshtamp (Android)

## Назначение

**Timeshtamp** — офлайн Android-приложение для штамповки даты/времени (`дд.мм.гггг чч:мм:сс`) на фото. **minSdk 30**, без `INTERNET`.

См. также: [ROADMAP.md](ROADMAP.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/TESTING.md](docs/TESTING.md), [docs/UI_STYLE.md](docs/UI_STYLE.md).

## Главный пайплайн

```
Camera / Batch / Share → PhotoProcessingService.processSingle
  → originals + StampRenderer → stamped → Room → Gallery
Gallery re-stamp → read original URI only → restamp (save-before-delete)
```

**Инварианты:**
- Re-stamp **только** из `originalContentUri`
- `restamp`: save new stamped → update Room → delete old stamped
- Batch: ошибка одного файла не останавливает очередь
- Originals `.nomedia` **всегда** (`StorageVisibilityManager.ensureOriginalsHidden`)

## Структура

```
app/                 # MainActivity, NavHost, ShareReceiveActivity, Theme
core/domain/         # Models, ProcessingError, TimeAdvance, AppThemeMode
core/stamp/          # StampRenderer, BitmapUtils
core/storage/        # PhotoProcessingService, MediaStore, Room, DataStore
core/ui/             # TimeshtampDimens, TimeshtampColors, shared Compose
feature/camera/      # CameraController (flash/focus), CameraScreen
feature/gallery/     # Gallery + viewer re-stamp
feature/batch/       # Batch import
feature/settings/    # Stamp style, theme, visibility
docs/                # ARCHITECTURE, TESTING, UI_STYLE
scripts/             # adb-install-debug.ps1
```

## Где писать код / тесты

| Задача | Модуль | Тесты |
|--------|--------|-------|
| Штамп на bitmap | `core:stamp` | `StampLayoutCalculatorTest`, instrumented |
| Pipeline | `core:storage` | `PhotoProcessingServiceTest`, `PhotoDaoTest` |
| Viewfinder overlay | `feature:camera` | `CameraStampMapperTest` |
| UI ViewModels | `feature:*` | `*ViewModelTest` |
| Manifest / layout | `app` | `ProjectLayoutTest`, `RegressionKnownIssuesTest` |

## Отказоустойчивость

- `PhotoProcessingService` → `Result<PhotoRecord>` + `ProcessingError.userMessage()`
- OOM — пробрасывать; остальное — graceful snackbar/toast
- Gallery/Batch: `isProcessing` / `try/finally` на batch
- Camera flash/torch/focus — **только** через `CameraController`, не ломать ViewPort

## UI / Theme

- App theme: `app/ui/theme/` — light + dark, `AppThemeMode` в DataStore
- Semantic colors: `core/ui/TimeshtampColors.kt`
- Камера и gallery viewer — immersive dark (исключение из app theme)
- Отступы: `TimeshtampDimens`, не magic numbers

## Хранилище

- `DCIM/Timeshtamp/originals/` — backup, **всегда** `.nomedia`
- `DCIM/Timeshtamp/stamped/` — видимые фото (если не hide-all)
- Toggle «Скрыть всю папку Timeshtamp» → `.nomedia` на root

## Разрешения

Разрешено: `CAMERA`, `READ_MEDIA_IMAGES`, legacy storage (maxSdk).

Запрещено: `INTERNET`, `ACCESS_NETWORK_STATE`.

## Команды

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat test
.\gradlew.bat clean
.\scripts\adb-install-debug.ps1
```

## Типичные ошибки агента

- Штамп / MediaStore из Composable напрямую
- Re-stamp со stamped URI
- Добавление INTERNET «для удобства»
- Flash/focus мимо `CameraController`
- Отключение `.nomedia` на originals

## Чеклист перед коммитом

- [ ] `.\gradlew.bat test` — OK
- [ ] Нет INTERNET в merged manifest
- [ ] Docs синхронизированы (README minSdk, ROADMAP при смене scope)

## Референс

Десктопная логика: `Timestamp-Stamper-p27/timestamp_stamper/core.py`
