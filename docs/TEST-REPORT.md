# Отчёт проверки 1.0.0 — 2026-12-20

Поставка: [устанавливаемый remapped JAR](../build/libs/vivecraft-torch-particles-1.0.0.jar),
[исходники JAR](../build/libs/vivecraft-torch-particles-1.0.0-sources.jar),
полный Gradle-проект в корне репозитория и [README](../README.md).

## Зафиксированная среда

Minecraft 1.21.1; Fabric Loader 0.16.14; Fabric API 0.116.6+1.21.1;
Vivecraft 1.21.1-1.3.19-fabric; Loom 1.13.6; Wrapper 8.14.3;
Mojang official mappings 1.21.1; JDK Temurin 21.0.13.1; target/release 21;
JUnit Jupiter 5.11.4 / Platform launcher 1.11.4.

Официальные источники, проверенные сигнатуры, transform и решение проблемы порядка событий:
[API-RESEARCH.md](API-RESEARCH.md).
В среде не найден установленный профиль пользователя; его файлы/версии не менялись.

## Автоматические тесты и JAR

`./gradlew clean build --warning-mode all` — успешная чистая сборка и 25 тестов,
0 failures, 0 errors, 0 skipped. Последний чистый запуск — без предупреждений Gradle.
Также отдельно выполнена команда `./gradlew test --warning-mode all`.

| Набор | Тестов | Что проверяется |
|---|---:|---|
| TorchTipTransformTest | 6 | перенос, вращения/roll, scale 0.5/1/2, локальная поправка, зеркалирование, NaN/Inf, swing рук |
| EmissionLimiterTest | 4 | 8/4 в течение минуты с округлением, обе руки/общий cap, дубли тика, сброс и отсутствие lag/catch-up burst |
| ConfigManagerTest | 5 | частичный JSON/defaults, типы/диапазоны/версия, создание/сохранение, повреждение при reload и перед toggle |
| TorchParticleEmitterTest | 10 | типы частиц/руки, fakes pose/inventory/sink, мир/предмет/пауза/VR-off/tracking, extra passes, vanilla settings, debug cap, скорость дыма |

Артефакт проверяется задачей `verifyRelease`, включённой в `check/build`:
metadata client-only, правильные id/version, реальный client entrypoint и Mixin внутри,
Java class major 65, namespace intermediary; нет вложенных библиотек/JAR, Minecraft,
классов Vivecraft или smoke-кода.

Релизный файл: `build/libs/vivecraft-torch-particles-1.0.0.jar`, **40 755 байт**.
SHA-256:

```text
3e143d84248c76263cef8927b1e08f630ecd5c780a74abccf1aee734ac208b6a
```

Проверяемые данные: [clean-build.log](validation/clean-build.log),
[standalone-test.log](validation/standalone-test.log),
[JUnit HTML](../build/reports/tests/test/index.html).

## Реальный запуск desktop-клиента

Тестовая машина: Linux, Intel Core i5-8265U, Mesa Intel UHD Graphics 620,
OpenGL 4.6. Это не целевой Windows 11 / RTX 5060 Laptop из спецификации.

1. Базовый `runClient` с Fabric API и Vivecraft загрузил ресурсы и наш мод и корректно завершился.
2. `runClient -PsmokeTest` — успешный автоматический тест после загрузки ресурсов:
   реальный класс Vivecraft загружен и содержит применённый Mixin;
   VR не активен, адаптер отказывается выдавать позу;
   реальный Fabric callback зарегистрировал `/vrtorch` без конфликта с Vivecraft;
   dispatcher выполнил status/toggle/debug/reload, конфиг восстановлен, счётчики запросов равны нулю.
3. `runClient -PsmokeTest -PcompatSmoke` — тот же тест успешно выполнен с дополнительным профилем:

| Артефакт профиля | Фактическая версия внутри JAR |
|---|---|
| Sodium `mc1.21.1-0.6.13-fabric` | 0.6.13+mc1.21.1 |
| Sodium Dynamic Lights `fabric-1.21.1-1.0.10` | **1.0.9** — так помечен опубликованный JAR |
| Sodium Options API `fabric-1.21.1-1.0.10` | 1.0.10 |
| Reese's Sodium Options `mc1.21.4-1.8.3+fabric` | 1.8.3+mc1.21.4; официальный multi-target для 1.21.1, manifest Minecraft >=1.21 / Sodium >=0.6.5 |
| Iris `1.8.8+1.21.1-fabric` | 1.8.8+mc1.21.1 |

Forge Config API Port 21.1.0, MixinSquared 0.2.0-beta.6, NightConfig 3.8.0,
ANTLR 4.13.1, GLSL Transformer 2.0.1 и JCPP 1.4.14 взяты из оригинальных вложенных JAR этих модов
для dev-runtime. Наш релиз их не содержит и не требует.

Iris сообщил, что shaders отключены: shaderpack не выбран.
Строка успешного завершения: `VRTORCH_SMOKE_PASS`, затем Minecraft `Stopping!` и Gradle `BUILD SUCCESSFUL`.
Эти запуски проверяют загрузку/команды **без игрового мира**; частицы в VR и освещение мира ими не проверяются.
Клиентский source команды в smoke — test double для сбора feedback; регистрация и dispatcher настоящие.

Логи: [desktop-smoke.log](validation/desktop-smoke.log),
[desktop-compat-smoke.log](validation/desktop-compat-smoke.log),
[консоль базового smoke](validation/desktop-smoke-console.log),
[консоль совместного smoke](validation/desktop-compat-smoke-console.log).

В совместном профиле остаются предупреждения сторонних модов: рекомендации Mod Menu/Sodium Extra,
dev refmap Forge Config API Port, отсутствующие старые `me.jellysquid` targets, driver workaround,
metadata resource packs Dynamic Lights/Options API, отдельные ванильные/Vivecraft shader uniforms и звуки.
Они не привели к падению desktop smoke. Их влияние на освещение/рендер мира и реальный VR не проверено;
отчёт не утверждает полную проверку графической совместимости.

## Исправленные проблемы при разработке

- Loom 1.10.5 отверг релиз Vivecraft, собранный Loom 1.13: выбран совместимый Loom, проверка версии не отключалась.
- Первый dev-запуск Vivecraft упал из-за удалённых Loom вложенных библиотек (`CommentedConfig`);
  теперь оригинальные bundled libraries присутствуют в dev-runtime, но не в нашем релизе.
- Метаданные Modrinth не полностью описывали helper-зависимости Dynamic Lights/Options API;
  проверены manifests JAR и подобрана полная цепочка для изолированного smoke-профиля.
- Пост-tick pose оказался ещё старым внутри Fabric END_CLIENT_TICK: добавлен узкий postTick-tail hook.
- Начальная скорость дыма исправлена по байткоду ванильного конструктора и регрессионному тесту.
- Верх красного спрайта отличается от torch/soul на один пиксель: учтён отдельно.
- Toggle больше не перезаписывает повреждённый внешним редактором конфиг до reload.

## Что не выполнено

**VR-оборудование недоступно.** Не выполнены реальные проверки рук/левши, roll и движения,
точности кончика 0.05–0.10 блока, world scale, потери физического трекинга,
переходов desktop/VR, стереоскопических проходов, ресурс-паков и шейдеров в VR.
Fakes и математические тесты не заменяют эти сценарии.
Seated mode намеренно отключён.

CPU/GPU frame time, p95/p99 и целевой ориентир <=0.2 мс **не измерены**.
Частоты/caps проверены симуляцией; фактическое количество видимых частиц дополнительно зависит от vanilla filtering.
Полный ручной чек-лист и методика измерения: [README](../README.md#ручная-приёмка-в-vr--ещё-не-выполнена).
