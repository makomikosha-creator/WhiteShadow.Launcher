# WhiteShadow Client (Fabric, Minecraft 1.20.1)

## Сборка
1. Установите JDK 17 и Gradle 8.5+ (или откройте проект в IntelliJ IDEA - он сам всё сделает).
2. В папке проекта один раз: `gradle wrapper --gradle-version 8.5`
3. `gradlew build` (Windows: `build.bat`)
4. Готовый мод: `build/libs/WhiteShadowClient-1.0.0.jar`

## Запуск
1. Установите Minecraft 1.20.1 и Fabric Loader 0.15.11+ (https://fabricmc.net/use/installer/).
2. Положите `Fabric API 0.92.2+1.20.1` и `WhiteShadowClient-1.0.0.jar` в `.minecraft/mods`.
3. Запустите профиль Fabric 1.20.1.
4. **Right Shift** - открыть меню WhiteShadow (модули, перемещение HUD, прицел).
Настройки сохраняются в `.minecraft/config/whiteshadow.json`.

## Тест без установки
`gradlew runClient`
