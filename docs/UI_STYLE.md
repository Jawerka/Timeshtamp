# UI Style Guide — Timeshtamp

Единый справочник по интерфейсу приложения. При добавлении новых экранов и правках UI **опирайтесь на этот документ** и компоненты модуля `:core:ui`.

## Принципы

1. **Material 3** — `app/ui/theme/` (light + dark), настройка `AppThemeMode` в DataStore.
2. **Один экран — один Scaffold** — внутри вкладки используйте `TimeshtampScreenScaffold`; внешний `NavigationBar` уже даёт нижний inset в `TimeshtampNavHost`.
3. **Карточки для групп настроек** — связанные блоки оборачивайте в `TimeshtampSectionCard`, не оставляйте «висящий» текст на пустом фоне.
4. **Прокрутка вместо пустого низа** — контентные экраны (импорт, настройки) через `TimeshtampScrollColumn`, не `Column(fillMaxSize)` без scroll.
5. **Дата/время — один компонент** — `DateTimeStampField` на всех экранах; на камере — `DateTimeFieldStyle.CameraOverlay`.

## Токены (`TimeshtampDimens`)

| Токен | Значение | Назначение |
|-------|----------|------------|
| `screenHorizontal` | 16 dp | Отступы экрана по горизонтали |
| `screenVertical` | 16 dp | Отступы экрана по вертикали |
| `sectionSpacing` | 16 dp | Между секциями / карточками |
| `sectionInnerSpacing` | 12 dp | Внутри карточки |
| `chipSpacing` | 8 dp | Между чипами, кнопками в ряду |
| `gridSpacing` | 8 dp | Сетка галереи |
| `gridMinCell` | 108 dp | Мин. ширина ячейки галереи |
| `thumbnailRadius` | 10 dp | Скругление превью |
| `cardElevation` | 1 dp | Tonal elevation карточки |
| `emptyStatePadding` | 24 dp | Empty state |

Источник: `core/ui/.../TimeshtampDimens.kt`.

## Компоненты (`:core:ui`)

| Компонент | Когда использовать |
|-----------|-------------------|
| `TimeshtampScreenScaffold` | Любой экран с заголовком (галерея, импорт, настройки, онбординг) |
| `TimeshtampTopAppBar` | Стандартный верхний бар; опциональный `subtitle` (счётчик фото) |
| `TimeshtampScrollColumn` | Прокручиваемый контент с едиными отступами |
| `TimeshtampSectionCard` | Группа связанных элементов (стиль, смещение, переключатели) |
| `TimeshtampSectionHeader` | Заголовок секции + необязательный подзаголовок |
| `DateTimeStampField` | Выбор даты/времени (импорт, камера) |
| `TimeshtampEmptyState` | Пустая галерея и аналогичные состояния |
| `TimeshtampProgressBlock` | Линейный прогресс + подпись (импорт, диалоги) |
| `StampSettingsPreview` | Живое превью штампа в настройках (стиль + расположение) |

## Экраны

### Камера
- Без TopAppBar (полноэкранный preview).
- Preview `FIT_CENTER`, ViewPort из `PreviewView.getViewPort()` — preview и съёмка с одним crop, без зума.
- Штамп на viewfinder: layout через `CameraStampMapper` по размеру preview Box.
- `DateTimeStampField` + FAB снизу.
- Snackbar для ошибок.

### Галерея
- `TimeshtampTopAppBar` с subtitle «N фото» (не `LargeTopAppBar`).
- В режиме выбора: действия «Поделиться» / «Удалить» в **верхней** панели.
- Сетка: `TimeshtampDimens.gridSpacing`, отступы 16 dp.
- Пустое состояние: `TimeshtampEmptyState`.

### Импорт
- Карточка с базовой датой/временем.
- Две primary-кнопки выбора файлов (короткие подписи).
- Прогресс: `TimeshtampProgressBlock` (без второго `CircularProgressIndicator`).

### Настройки
- Каждый логический блок — `TimeshtampSectionCard`.
- Штамп: одна карточка с **живым превью** (`StampSettingsPreview`), стилем, расположением и кнопкой перегенерации.
- Слайдеры и переключатели разнесены по карточкам.

## Типографика

Используйте роли Material 3, не произвольные размеры:

| Роль | Пример |
|------|--------|
| `titleMedium` | Заголовок секции |
| `titleLarge` | Значение даты/времени, empty state title |
| `labelLarge` | Подпись поля |
| `bodyMedium` | Основной текст |
| `bodySmall` | Подсказки, вторичный текст |
| `labelSmall` | Метки на превью |

Исключение: мини-штамп на превью в сетке галереи — `10.sp` (ограничение ячейки).

## Кнопки

| Тип | Когда |
|-----|-------|
| `Button` (filled) | Главное действие экрана (снять, выбрать файлы, онбординг) |
| `OutlinedButton` | Вторичное / дата-время |
| `TextButton` | Диалоги, «Все» в selection mode, сохранить в TopAppBar |
| `IconButton` | Действия в toolbar (share, delete, close) |

Иконки даты/времени: `CalendarMonth` + `Schedule`, отступ текста от иконки — `iconTextGap` (8 dp).

## Bottom sheets

- Выбор даты/времени: `ModalBottomSheet` + `DateWheelSheet` / `TimeWheelSheet` (`feature:camera`).
- Редактор в галерее (viewer): кастомный overlay — допустимо для полноэкранного фото.

## Цвета

- Ошибки / удаление: `MaterialTheme.colorScheme.error`
- Вторичный текст: `onSurfaceVariant`
- Media chrome (камера, viewer): `TimeshtampColors` (`onMediaSurface`, `mediaScrim`, `successCapture`)
- Камера / viewer: чёрный scaffold — **не** следуют app light/dark theme

## Тёмная тема

- Настройки → «Оформление»: Система / Светлая / Тёмная
- Контентные экраны (галерея, импорт, настройки) — `MaterialTheme.colorScheme`
- Исключения: `CameraScreen`, `GalleryViewer` — фиксированный media-dark

## Чеклист для нового UI

- [ ] Отступы из `TimeshtampDimens`, не magic numbers
- [ ] Заголовок через `TimeshtampScreenScaffold` / `TimeshtampTopAppBar`
- [ ] Группы настроек в `TimeshtampSectionCard`
- [ ] Дата/время через `DateTimeStampField`
- [ ] Нет `LargeTopAppBar` без согласования
- [ ] Нет дублирующих primary-кнопок (верх + низ)
- [ ] Обновить этот документ при добавлении новых паттернов
