# Проверка сборки · 1.2.0

**Целевая версия:** Minecraft 1.21.11 · Yarn `1.21.11+build.6` · Fabric API `0.141.7+1.21.11` · Fabric Loader `0.18.0` · Java 21 · Fabric Loom 1.14.10 · Gradle 9.2.0.

Команда `./gradlew --no-daemon clean build -Pminecraft_version=1.21.11` завершилась с `BUILD SUCCESSFUL`. Итог: `build/libs/YNG-Staff-Client-1.21.11-1.2.0.jar`. ZIP-проверка (`unzip -t`) прошла без ошибок. В JAR присутствуют `FpvController`, три FPV mixin-класса, `YngClickGuiScreen`, `ExternalMusicLibrary`, `fabric.mod.json` версии 1.2.0 и зарегистрированный mixin-конфиг. Вложенных JAR и `cakedrone`-классов нет; исходники, ресурсы и build-метаданные также больше не содержат интеграции CakeDrone.

SHA-256 JAR: `73590a8a6c31194aa6f29eca57fed2c8ac4340154b7af847a15e76dd121d4920`.

Исходный ZIP `YNG-Staff-Client-source-1.21.11-1.2.0.zip` также создан и прошёл `unzip -t`; в нём 116 файлов исходников, ресурсов и документации.

Проверена компиляция и упаковка. Игра не запускалась на компьютере пользователя; работа интерфейса в реальном Minecraft, аудиоустройство, FPV во время живого соединения и серверные ответы не проверялись. Не считать успешную сборку подтверждением допустимости конкретных staff-команд или серверных разрешений.
