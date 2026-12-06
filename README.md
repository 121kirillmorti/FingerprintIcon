# Fingerprint Icon

Xposed-модуль для замены иконки отпечатка на экране блокировки Android.

Работает через **libxposed API 102** (Vector / LSPosed), хук на
`com.android.systemui.keyguard.ui.view.DeviceEntryIconView`. Проверено на
Pixel 6a с Android 17 GSI (`CP3A.261005.002.A1`).

<p align="center">
  <img src="docs/icon.png" width="120" alt="Fingerprint Icon">
</p>

## Возможности

- **Свои PNG / SVG / фото** — прозрачность сохраняется, фон не добавляется.
- **Круглая маска** для фото (вкл/выкл).
- **Размер 25–250%** — иконка может быть больше штатной области.
- **Фигуры Material 3 Expressive** (MaterialShapes): Cookie 4/6/7/9/12,
  Clover 4/8, Burst, Soft burst, Boom, Flower, Puffy, Sunny, VerySunny,
  Gem, Pill, Arch, Fan, Arrow, Semicircle, Clamshell, Pentagon, Heart,
  круг, квадрат, сквиркл, овал, ромб, треугольник и др.
- **Анимации**: Pulse, Ripple, Кручение, Wobble, Morph, Bounce, Orbit.
- **Скорость анимации 25–300%** — отдельный слайдер.
- **Material You** — динамические цвета из обоев.
- Живое превью и применение без перезагрузки.

## Скриншот

![Интерфейс](docs/screenshot.png)

## Требования

- Android 12+ (тестировалось на Android 17 GSI)
- Root + [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next) (или Magisk)
- [Vector](https://github.com/JingMatrix/Vector) 2.2+ с libxposed API 102
- JDK 17 и Android SDK (build-tools 35.0.0, platform android-35) — только для сборки

## Сборка

```bash
./build.sh
```

Скрипт соберёт `build/`, сгенерирует debug-keystore (если его нет),
подпишет и создаст `FpIcon.apk`.

Зависимости, которые уже лежат в репозитории:

- `api-102.jar` — libxposed API 102 (Apache-2.0)
- `libs/androidsvg.jar` — AndroidSVG 1.4 (Apache-2.0)

## Установка

```bash
adb install --no-incremental -r FpIcon.apk
```

> **Важно:** используйте `--no-incremental`. При incremental-установке APK
> монтируется через incfs, и демон Vector (в своём mount namespace) не видит
> файл модуля — в логе появляется `Failed to find path of com.kotik.fpicon`.

Дальше:

1. Откройте менеджер Vector → Модули → включите **Fingerprint Icon**.
2. Добавьте в scope `com.android.systemui`.
3. Перезапустите SystemUI:
   ```bash
   su -c "killall com.android.systemui"
   ```
4. Откройте приложение **Fingerprint** и настройте иконку.

## Как это работает

- Модуль хукает конструктор `DeviceEntryIconView` и подменяет drawable
  у `iconView` на свой `StateListDrawable` для состояний
  `FINGERPRINT` (обычный и AOD).
- `ImageView.setImageDrawable` тоже хукается, чтобы возвращать иконку,
  если SystemUI пересоздаёт drawable.
- Настройки читаются из `ContentProvider` модуля
  (`content://com.kotik.fpicon.provider`), поэтому применяются без ребута.
- Отрисовка (`IconRenderer`) общая для приложения и SystemUI: превью
  совпадает с тем, что видно на локскрине.

## Безопасность

- Модуль не трогает Play Integrity, GMS и банковские приложения.
- Перед экспериментами сделайте бэкап SystemUI и конфигурации Vector.
- Если SystemUI не запускается — KernelSU Safe Mode (Volume Down ×3 при
  загрузке) или удаление модуля из `/data/adb/lspd/config`.

## Лицензия

Код проекта — MIT (см. `LICENSE`).

Сторонние компоненты:

- libxposed API — Apache License 2.0
- AndroidSVG — Apache License 2.0
