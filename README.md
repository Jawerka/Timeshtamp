# Timeshtamp

Офлайн Android-приложение для нанесения штампа даты и времени на фотографии. Формат штампа: `дд.мм.гггг чч:мм:сс`. Все операции выполняются локально на устройстве, без сети и облачных сервисов.

**Application ID:** `com.timeshtamp.app`  
**minSdk:** 30 (Android 11)  
**targetSdk / compileSdk:** 34

## Возможности

- **Камера** — съёмка с живым оверлеем штампа, колёса выбора даты и времени, вспышка и фонарик, tap-to-focus
- **Галерея приложения** — просмотр обработанных снимков, pinch-to-zoom, повторная штамповка из оригинала
- **Пакетный импорт** — обработка нескольких файлов с автоматическим сдвигом времени
- **Share Intent** — приём JPEG/PNG из других приложений
- **Настройки** — стиль штампа, смещение времени между снимками, тема оформления, видимость папки в системной галерее
- **Сохранение времени** — последняя установленная дата/время сохраняется между запусками и перезагрузкой устройства

## Хранение данных

| Путь | Назначение |
|------|------------|
| `DCIM/Timeshtamp/originals/` | Оригиналы без штампа (скрыты от системной галереи через `.nomedia`) |
| `DCIM/Timeshtamp/stamped/` | Основные фото со штампом |
| DataStore | Настройки и последнее время штампа |
| Room | Метаданные обработанных фото |

Повторная штамповка всегда выполняется из `originals/`, а не из уже обработанной копии.

## Архитектура

Многомодульный проект на Kotlin, Jetpack Compose, Hilt, CameraX, Room, DataStore.

| Модуль | Назначение |
|--------|------------|
| `app` | Точка входа, навигация, Share activity, онбординг |
| `core:domain` | Модели, формат времени, валидация, сдвиг времени |
| `core:stamp` | Рендер штампа, работа с Bitmap и EXIF |
| `core:storage` | MediaStore, Room, DataStore, `PhotoProcessingService` |
| `core:ui` | Общие UI-компоненты и токены оформления |
| `feature:camera` | CameraX, оверлей, wheel pickers |
| `feature:gallery` | Сетка, просмотр, re-stamp |
| `feature:batch` | Пакетный импорт |
| `feature:settings` | Настройки смещения и `.nomedia` |

Подробнее: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## Ограничения и безопасность

- В манифесте **нет** разрешений `INTERNET` и `ACCESS_NETWORK_STATE`
- Нет аналитики, рекламы и облачной синхронизации
- Разрешения: `CAMERA`, `READ_MEDIA_IMAGES`, legacy storage (ограничено `maxSdk`)

## Требования для сборки

- JDK 17
- Android SDK (API 34)
- Windows / Linux / macOS

## Локальная сборка

```bash
./gradlew assembleDebug
```

Windows:

```powershell
.\gradlew.bat assembleDebug
```

Release-сборка:

```bash
./gradlew assembleRelease
```

## Тесты

Unit-тесты (JVM, без устройства):

```bash
./gradlew test
```

Instrumented-тесты (эмулятор или устройство):

```bash
./gradlew connectedDebugAndroidTest
./gradlew :core:stamp:connectedDebugAndroidTest
```

Подробнее: [docs/TESTING.md](docs/TESTING.md)

## Установка на устройство

```powershell
.\scripts\adb-install-debug.ps1
adb shell pm grant com.timeshtamp.app android.permission.CAMERA
adb shell pm grant com.timeshtamp.app android.permission.READ_MEDIA_IMAGES
```

## CI/CD (GitHub Actions)

### CI

Workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) запускается при push и pull request в `main` / `master`:

1. `./gradlew test`
2. `./gradlew assembleDebug`
3. Загрузка `app-debug.apk` как artifact

### Release

Workflow [`.github/workflows/release.yml`](.github/workflows/release.yml) запускается при push тега `v*`, например `v1.0.0`:

1. Unit-тесты
2. `assembleRelease`
3. Публикация APK в GitHub Releases

Создание релиза:

```bash
git tag v1.0.0
git push origin v1.0.0
```

#### Подпись release (опционально)

Для production-подписи добавьте secrets в репозиторий:

| Secret | Описание |
|--------|----------|
| `ANDROID_KEYSTORE_BASE64` | Keystore в base64 |
| `ANDROID_KEYSTORE_PASSWORD` | Пароль keystore |
| `ANDROID_KEY_ALIAS` | Alias ключа |
| `ANDROID_KEY_PASSWORD` | Пароль ключа |

Если secrets не заданы, release подписывается debug-ключом (подходит для тестовых сборок из CI).

## Иконка приложения

Векторная иконка основана на концепции «камера + фотографии» с блоком штампа даты/времени на снимке. Исходник SVG: [docs/icon/timeshtamp-icon.svg](docs/icon/timeshtamp-icon.svg). Adaptive icon: `app/src/main/res/drawable/ic_launcher_foreground.xml`.

## Документация

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — архитектура
- [docs/AUDIT.md](docs/AUDIT.md) — аудит и план развития
- [ROADMAP.md](ROADMAP.md) — roadmap версий
- [docs/TESTING.md](docs/TESTING.md) — тестирование
- [docs/UI_STYLE.md](docs/UI_STYLE.md) — UI-гайд

## Скрипты

| Скрипт | Назначение |
|--------|------------|
| `scripts/adb-install-debug.ps1` | Сборка и установка debug APK |
| `scripts/adb-push-test-images.ps1` | Тестовые изображения для Share intent |
