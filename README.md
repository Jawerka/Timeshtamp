# Timeshtamp

Офлайн Android-приложение для нанесения штампа даты/времени на фотографии.

- **minSdk 24** (Android 7.0)
- Камера с живым оверлеем и колёсами даты/времени
- Галерея приложения с re-stamp из оригинала
- Импорт и Share Intent
- Хранение в `DCIM/Timeshtamp/`

## Сборка

```powershell
cd D:\Documents\Projects\apps\apk\Timeshtamp
.\gradlew.bat assembleDebug
```

Требуется JDK 17 и Android SDK (API 34).

## Тесты

```powershell
.\gradlew.bat test
.\gradlew.bat :core:stamp:connectedDebugAndroidTest
```

## Установка через ADB

```powershell
.\scripts\adb-install-debug.ps1
```

См. [docs/TESTING.md](docs/TESTING.md) и [AGENTS.md](AGENTS.md).
