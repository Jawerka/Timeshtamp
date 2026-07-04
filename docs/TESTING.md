# Testing — Timeshtamp

## Unit-тесты (JVM)

```powershell
.\gradlew.bat test
.\gradlew.bat :core:storage:test
.\gradlew.bat :feature:camera:test
```

Ключевые классы: `PhotoProcessingServiceTest`, `PhotoDaoTest`, `NomediaPolicyTest`, `BitmapUtilsTest`, `CameraStampMapperTest`, `CameraViewModelTest`.

**minSdk 30** — instrumented matrix: API 30 / 34.

## Instrumented

Эмулятор API 30 / 34:

```powershell
adb devices
.\gradlew.bat :core:stamp:connectedDebugAndroidTest
.\gradlew.bat connectedDebugAndroidTest
```

## ADB — установка

```powershell
.\scripts\adb-install-debug.ps1
adb shell pm grant com.timeshtamp.app android.permission.CAMERA
adb shell pm grant com.timeshtamp.app android.permission.READ_MEDIA_IMAGES
```

## ADB — Share intent

```powershell
.\scripts\adb-push-test-images.ps1
adb shell am start -a android.intent.action.SEND -t image/jpeg `
  --eu android.intent.extra.STREAM file:///sdcard/Download/timeshtamp_sample.jpg `
  -n com.timeshtamp.app/.ShareReceiveActivity
```

## Логи

```powershell
adb logcat | Select-String Timeshtamp
```

## Чеклист перед релизом

- [ ] `assembleRelease` без ошибок
- [ ] Нет `INTERNET` в merged manifest
- [ ] Съёмка + галерея + share на API 30+ устройстве или эмуляторе
- [ ] Re-stamp не трогает original
- [ ] Unit-тесты зелёные
