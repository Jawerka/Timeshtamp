# AGENTS.md — Timeshtamp (Android)

## Назначение

**Timeshtamp** — офлайн Android-приложение для штамповки даты/времени (`дд.мм.гггг чч:мм:сс`) на фото. **minSdk 30** (Android 11), без `INTERNET`.

## Структура

```
app/                 # MainActivity, NavHost, ShareReceiveActivity
core/domain/         # Модели, TimeAdvance, StampFormat, валидация
core/stamp/          # StampRenderer, BitmapUtils
core/storage/        # MediaStore, Room, DataStore, PhotoProcessingService
core/ui/             # TimeshtampDimens, общие Compose-компоненты
feature/camera/      # CameraX + wheel pickers
feature/gallery/     # Галерея + re-stamp
feature/batch/       # Пакетный импорт
feature/settings/    # Настройки смещения и .nomedia
docs/                # ARCHITECTURE.md, TESTING.md, UI_STYLE.md
scripts/             # ADB PowerShell скрипты
```

## Окружение

- JDK **17**
- Android SDK API **34**
- Сборка: `.\gradlew.bat assembleDebug`
- Application ID: `com.timeshtamp.app`

## Тесты

```powershell
.\gradlew.bat test
.\gradlew.bat :core:stamp:connectedDebugAndroidTest
.\scripts\adb-install-debug.ps1
```

## Архитектурные правила

1. Бизнес-логика штамповки — только `core:stamp` и `PhotoProcessingService`
2. UI — в `feature:*` и `app`, без прямой записи в MediaStore из Composable
3. Re-stamp **всегда** из `originals/`, не с stamped-копии
4. Ошибка одного файла в batch **не прерывает** очередь
5. **Не добавлять** INTERNET, аналитику, облако

## Хранилище

- `DCIM/Timeshtamp/originals/` — бэкап без штампа
- `DCIM/Timeshtamp/stamped/` — основные фото
- `.nomedia` управляется `StorageVisibilityManager`

## Разрешения

Разрешено: `CAMERA`, `READ_MEDIA_IMAGES`, legacy storage (maxSdk).

Запрещено: `INTERNET`, `ACCESS_NETWORK_STATE`.

## Типичные задачи

| Задача | Где править |
|--------|-------------|
| Баг штампа | `core/stamp/StampRenderer.kt` + тест |
| Путь DCIM | `core/storage/StoragePaths.kt` |
| Камера | `feature/camera/` |
| Share | `app/ShareReceiveActivity.kt` |
| Настройки смещения | `feature/settings/`, DataStore keys |
| UI / стиль экранов | `core/ui/`, `docs/UI_STYLE.md` |

## Чеклист перед коммитом

- [ ] `.\gradlew.bat test` — OK
- [ ] Нет INTERNET в merged manifest
- [ ] AGENTS.md актуален при смене модулей/команд

## Референс

Десктопная логика: `Timestamp-Stamper-p27/timestamp_stamper/core.py`
