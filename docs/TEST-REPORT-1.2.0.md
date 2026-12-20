# Проверка 1.2.0 — 2026-12-20

## Результат

- Defaults: `maxParticlesPerSecond=8`, `redstoneTorch.enabled=true`.
  Явно сохранённые значения существующего конфига не перезаписываются.
- Живые FLAME/SOUL_FLAME следуют за кончиком своей логической руки,
  включая текущую и предыдущую позиции интерполяции и bounding box.
- Дым, красная пыль, debug и чужие частицы не привязываются.
- Создание частиц остаётся на клиентских тиках. Render-hook только переносит живой огонь,
  не более одного раза за VR frameIndex; дополнительные глаза/GUI/mirror/scope не увеличивают эмиссию.
- При смене предмета/слота, потере позы, смене мира или отключении эффекта пламя удаляется.
  Истёкшие экземпляры освобождаются; защита списка — 64 частицы на руку.

## Сборка и тесты

`./gradlew clean build --warning-mode all` и `./gradlew test --warning-mode all` прошли.
42 JUnit-теста: 0 failures, 0 errors, 0 skipped.
Новые тесты проверяют независимость рук, отсутствие переноса дыма/пыли/debug,
перенос обоих концов интерполяции, одинаковые render passes, потерю позы, сброс,
истечение жизни, ограничение памяти, публикацию/очистку якорей из tick-эмиттера и новые defaults.
Прежние проверки математики, scale/roll, лимитов, конфига и его миграции сохранены.

Дополнительно повторно сверены точный Vivecraft 1.3.19 JAR и исходники `VRRenderer` / `VRClientAPIImpl`:
есть LEFT/RIGHT world passes, frameIndex, render pose, интерполированный worldScale.
Подробнее — [API-RESEARCH.md](API-RESEARCH.md).

Desktop smoke на реальном Minecraft 1.21.1 / Fabric Loader 0.16.14 / Fabric API 0.116.6+1.21.1 / Vivecraft 1.3.19:

| Профиль | Результат |
|---|---|
| Без Mod Menu | PASS: загрузка, команды, отсутствие эмиссии без VR, vanilla Minimal, новый Particle Mixin |
| Mod Menu 11.0.3 + Sodium 0.6.13 + Sodium Dynamic Lights + Iris 1.8.8 | PASS: те же проверки, плюс открытие/рендер GUI, Save/Cancel/Reset, scroll/resize и default budget 8 |

`VRTORCH_ATTACHMENT_SMOKE_PASS` использует тестовый подкласс настоящего `Minecraft Particle`:
проверены шесть полей позиций, native `setPos`/bounding box и `remove` через применённый Mixin.
Контрольный экземпляр с типом SMOKE не перемещается и не удаляется.
Эти экземпляры не добавляются в игровой мир; проверка не заменяет визуальный тест настоящего огня в VR.
Успешные запуски закончились `BUILD SUCCESSFUL`, клиенты закрылись автоматически.

Профили и helper-зависимости те же, что в [1.1.0](TEST-REPORT-1.1.0.md).
Сохранены известные upstream warnings о старых Sodium targets/refmap, звуках и отдельных shader uniforms.
Shaderpack выключен. Проверка проводилась на Linux / Intel UHD Graphics 620.

Логи: [clean-build](validation/1.2.0/clean-build.log), [test](validation/1.2.0/test.log),
[без Mod Menu](validation/1.2.0/no-modmenu-console.log), [совместный профиль](validation/1.2.0/compat-console.log).

## Артефакт

[build/libs/vivecraft-torch-particles-1.2.0.jar](../build/libs/vivecraft-torch-particles-1.2.0.jar), 74 739 байт.

```text
SHA-256: e151f1a06d9d7f08bf31ba25911a78575c1edf8bc0440e719c42e537bfda050c
```

`verifyRelease` подтвердил client-only metadata, Java 21, intermediary namespace,
entrypoints, GUI/иконку, три Mixin и отсутствие bundled Minecraft/Vivecraft/Mod Menu,
вложенных JAR и smoke-кода. Исходники также есть в `build/libs/*-1.2.0-sources.jar`.

## Ограничения

VR-оборудование разработчику недоступно. Фактическое отсутствие шлейфа при быстрых движениях,
точность render-pose в шлеме, оба глаза, нестандартные модели/world scale и шейдеры в мире
нужно проверить повторно на оборудовании пользователя. CPU/GPU frame time и p95/p99 не измерялись.
Seated mode остаётся выключенным. Калибровка и сохранённые настройки профиля автоматически не сбрасываются.
