# WhiteShadow - клиент + лаунчер

```
WhiteShadow/
  launcher/   <- ОТДЕЛЬНЫЙ ЛАУНЧЕР (Python, собирается в WhiteShadowLauncher.exe)
  client/     <- мод WhiteShadow Client для Fabric 1.20.1 (Java, собирается в .jar)
  .github/    <- автосборка в облаке: получаете готовый .exe без установки программ
```

## Как получить .exe

### Способ A - без установки чего-либо (GitHub Actions, ~5 минут)
1. Создайте репозиторий на github.com и загрузите в него содержимое этой папки.
2. Вкладка **Actions** -> **Build WhiteShadow** -> **Run workflow**.
3. Когда сборка закончится, внизу страницы в **Artifacts** скачайте `WhiteShadowLauncher-exe` (внутри `WhiteShadowLauncher.exe`).
   Мод `WhiteShadowClient-1.0.0.jar` уже упакован внутрь exe.

### Способ B - локально на Windows
1. Установите Python 3.10+ (python.org, галочка *Add python.exe to PATH*).
2. Соберите мод (нужны JDK 17 и Gradle 8.5): `cd client` -> `gradle build`.
   Файл `client/build/libs/WhiteShadowClient-1.0.0.jar` скопируйте в `launcher/mods/`.
3. Запустите `launcher/build_exe.bat` -> готовый файл `launcher/dist/WhiteShadowLauncher.exe`.

Запустить без сборки exe: `launcher/run_from_source.bat`.

## Что умеет лаунчер
- Скачивает Minecraft, Java (не нужно ставить отдельно), Fabric и Fabric API.
- Профили: **1.20.1 Fabric + WhiteShadow**, 1.20.1 Vanilla, 1.8.9 Vanilla.
- Автоматически ставит мод WhiteShadow Client в папку модов.
- Ник, выбор версии, выделение ОЗУ (2-16 ГБ), проверка/восстановление файлов.
- Настройки сохраняются, кнопки быстрого открытия папок игры, модов и журнала.
- Данные игры: `%APPDATA%\.whiteshadow` (миры отдельно от обычного `.minecraft`).

## Важно знать
- Вход **офлайн** (по нику): подходит для одиночной игры и серверов с offline-mode.
  Серверы с лицензионной проверкой требуют Microsoft-авторизацию - её можно добавить отдельно.
- Windows SmartScreen/антивирус могут ругаться на неподписанный exe, собранный PyInstaller:
  «Подробнее» -> «Выполнить в любом случае».
- В игре меню клиента открывается на **Right Shift**.
- Для 1.8.9 пока доступен только Vanilla: мод WhiteShadow для 1.8.9 нужно делать отдельно (Forge/Legacy Fabric).
- Мод для Fabric не проверялся компиляцией. Если задача `mod` в Actions упадёт - пришлите лог,
  исправлю; exe всё равно соберётся.
