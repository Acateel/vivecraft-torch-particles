# Проверка 1.1.0 — 2026-12-20

Изменения подготовлены по пользовательским скриншотам предыдущей версии из настоящего VR.
Разработчик не имеет VR-оборудования; новая версия проверена автоматически и в desktop-клиенте.

## Изменения

- Линейный размер огня/дыма/пыли — 50% ванильного (`particleScale=0.5`).
- Частоты torch/soul — 4 огня и 2 дыма в секунду на руку, redstone — 2 пыли/с, выключен по умолчанию.
- Общий бюджет по умолчанию — 12/с, жёсткие пределы 40/с и 2/тик сохранены.
- Конфиг v1 переносится в v2 с однократным уменьшением частот и резервной копией `.v1.bak`.
  Калибровка и флаги включения сохраняются; reload больше не уменьшает перенесённые значения.
- Добавлены оригинальная [иконка](../src/client/resources/assets/vivecraft_torch_particles/icon.png)
  и [экран настроек](validation/1.1.0/config-screen.png) через необязательный Mod Menu.
- Экран использует стандартные виджеты Minecraft; Cloth Config и YACL не добавлены.
  Доступны все используемые параметры, русский/английский языки, Save/Cancel/Reset и проверка диапазонов.

## Стек

Minecraft 1.21.1; Fabric Loader 0.16.14; Fabric API 0.116.6+1.21.1;
Vivecraft 1.21.1-1.3.19-fabric; Mod Menu 11.0.3 — compile-only / optional runtime;
Loom 1.13.6; Wrapper 8.14.3; Java 21; Mojang mappings; JUnit 5.11.4.
Публичный API Mod Menu проверен по официальным JAR и sources JAR; сведения — в [API-RESEARCH.md](API-RESEARCH.md).

## Выполненные проверки

`./gradlew clean build` и `./gradlew test`: 34 теста, 0 failures/errors/skipped.
Проверены прежние transform/roll/hand/world-scale сценарии, лимиты и жизненный цикл,
а также новые defaults, передача масштаба, миграция и backup, отсутствие повторной миграции,
черновик настроек, валидация, десятичная запятая и сохранение на диск.

Задача `verifyRelease` проверяет client-only metadata, Java 21, intermediary namespace,
наличие entrypoint, обоих Mixin, GUI, Mod Menu entrypoint и PNG; нет вложенных JAR,
классов Minecraft/Vivecraft/Mod Menu или smoke-кода.

Desktop smoke-тесты на Linux / Intel UHD Graphics 620:

| Профиль | Результат |
|---|---|
| Fabric API + Vivecraft, без Mod Menu | PASS: загрузка, команды, отсутствие эмиссии без VR, применение Mixin, ванильная фильтрация Minimal |
| То же + Mod Menu 11.0.3 | PASS: реальная фабрика Mod Menu, отрисовка экрана, ресурс иконки, scroll/resize, неверный ввод, Cancel/Save/Reset и файл настроек |
| Mod Menu + Sodium 0.6.13 + Sodium Dynamic Lights + Iris 1.8.8 | PASS: те же desktop/UI проверки; shaderpack выключен |

Во всех запусках используется реальный Minecraft/Fabric. UI-тест взаимодействует с настоящими vanilla widgets
и фабрикой Mod Menu; изменённая тестом конфигурация восстанавливается после проверки.
Вызов accessor с `force=false` и Minimal возвращает null: фильтрация настроек сохранена.
Перенос размера проверяется через particle sink; в VR визуальная оценка ещё нужна.
Применяется собственный экземпляр частицы, возвращённый стандартным фильтром, — чужие частицы не перехватываются.

Совместный профиль использует те же helper-зависимости, что и [проверка 1.0.0](TEST-REPORT.md):
Sodium Options API 1.0.10, Reese's 1.8.3, оригинальные вложенные библиотеки Iris/Dynamic Lights.
Mod Menu добавляет свой оригинальный bundled Placeholder API в dev-runtime.
У артефакта Sodium Dynamic Lights 1.0.10 внутренняя версия по-прежнему 1.0.9.
Оставшиеся upstream warnings о старых Sodium targets, refmap, отдельных shader uniforms/звуках
и проверке обновлений не привели к падению. Освещение и рендер игрового мира ими не проверялись.

Логи: [clean-build](validation/1.1.0/clean-build.log), [test](validation/1.1.0/test.log),
[без Mod Menu](validation/1.1.0/no-modmenu-console.log),
[Mod Menu](validation/1.1.0/modmenu-console.log), [совместный профиль](validation/1.1.0/compat-console.log).

## Поставка и ограничения

Устанавливаемый файл: [build/libs/vivecraft-torch-particles-1.1.0.jar](../build/libs/vivecraft-torch-particles-1.1.0.jar).
Размер: 68 366 байт. SHA-256:

```text
06b9063c2b21f8026d578ce7f253359a6a6f2350532536accdd129b0830a7ac8
```

В готовом JAR также проверено отображение accessor в intermediary `method_3282`,
так что ссылка на private-метод не осталась в development mappings.
Замените предыдущий JAR; два JAR с одним mod ID одновременно устанавливать нельзя.
Исходники — в репозитории и `build/libs/vivecraft-torch-particles-1.1.0-sources.jar`.

Не выполнены повторная проверка в шлеме, оценка визуального размера/плотности и удобства меню в VR,
стереоскопия, resource packs/шейдеры в мире, замеры CPU/GPU frame time и p95/p99.
Seated mode остаётся выключенным. Полный чек-лист — в [README](../README.md).
