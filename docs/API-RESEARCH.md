# Проверка API и зависимостей — 2026-12-20

Источник истины: [тег 1.21.1-1.3.19](https://github.com/Vivecraft/VivecraftMod/tree/1.21.1-1.3.19),
commit `82d30492273c847c5c6f75da6be3f542c34c9c09`;
[релиз Fabric](https://modrinth.com/mod/vivecraft/version/1.21.1-1.3.19-fabric), Modrinth version ID `SADSfiPo`.
Исходники получены из официального GitHub, сигнатуры дополнительно проверены компиляцией против релизного JAR.
Его SHA-1: `2c26215485a678456fdd7f95666768de84a7b235`.
Профиль пользователя с установленным Vivecraft в доступных каталогах Minecraft/Prism не обнаружен.

## Публичный API

[Общие Javadocs](https://vivecraft.github.io/javadoc/org/vivecraft/api/client/VRClientAPI.html)
использованы как отправная точка; поведение сверено с конкретным тегом, а не перенесено с текущей ветки.

| Проверенный метод | Использование |
|---|---|
| `VRClientAPI.instance()` | публичный singleton |
| `boolean isVRInitialized()`, `boolean isVRActive()` | выключение в desktop |
| `boolean isSeated()` | безопасное отключение seated |
| `VRPose getPostTickWorldPose()` | свежие мировые координаты после postTick, допускается null |
| `float getWorldScale()` | масштаб смещения, не мировой позиции |
| `VRPose.getHand(InteractionHand)` | логические руки |
| `VRBodyPartData.getPos()` → `Vec3` | world-space origin |
| `VRBodyPartData.getRotation()` → `Quaternionfc` | полная ориентация, включая roll |

Сверены [VRClientAPI](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/api/client/VRClientAPI.java),
[реализация](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/client/api_impl/VRClientAPIImpl.java),
[VRPose](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/api/data/VRPose.java)
и [VRBodyPartData](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/api/data/VRBodyPartData.java).
В 1.0/1.1 использовалась только tick-pose. В 1.2 `VRRenderingAPI` также определяет подходящий
world-pass, а `VRClientAPI.getWorldRenderPose()` даёт render-pose для следования уже живого пламени.
Эмиссия по-прежнему выполняется только на тиках.

## Время обновления и Mixin postTick

[MinecraftVRMixin](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/mixin/client_vr/MinecraftVRMixin.java)
выполняет `vrPlayer.preTick()` до вызова `Minecraft.tick()`, а `postTick()` — после него.
Fabric END_CLIENT_TICK находится внутри этого вызова, поэтому `getPostTickWorldPose()` там относится ещё к прошлому тику.
Это также прямо оговорено в API Javadoc. Взять post-tick pose в END без дополнительного хука было бы ошибкой.

Mixin в `VRPlayer.postTick()V` на `TAIL` завершает единственный запрос, созданный в Fabric END_CLIENT_TICK.
До вызова `TAIL` [VRPlayer](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/client_vr/gameplay/VRPlayer.java)
создаёт `vrdata_world_post` с текущими origin/rotation/scale.
Дубликат запроса не исполняется; проверяется тот же объект ClientLevel и жизненный цикл игрока.
Mixin `remap=false`, точная сигнатура `()V`, `defaultRequire=1`: нет молчаливого продолжения при изменении метода.
Он ничего не меняет в Vivecraft, Sodium или Iris и не использует `@Overwrite`.

## Трансформация предмета

Проверены [VivecraftItemRendering](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/client_vr/render/VivecraftItemRendering.java),
[ItemInHandRendererVRMixin](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/mixin/client_vr/renderer/ItemInHandRendererVRMixin.java),
[RenderHelper](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/client_vr/render/helpers/RenderHelper.java)
и [VRData](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/client_vr/VRData.java).

Факел определяется как `BLOCK_STICK`. Проверочный first-person grip:
`T(-.05, -.10 + .06*gunAngle/40, -.10) * Rx(-45° + gunAngle) * S(.7)`.
Мод **вызывает методы Vivecraft**, а не копирует этот код. В third-person используется его соответствующий метод.
По умолчанию `useLeftHandModelinLeftHand=false`: обе логические руки используют FIRST_PERSON_RIGHT_HAND,
а grip не зеркалируется. Для third-person renderer меняет руку с учётом reverseHands и применяет left display transform.
Эти ветки повторены в адаптере. Синтетическая swing-анимация предшествует grip.

Ванильный `ItemRenderer.render` применяет `model.getTransforms().getTransform(context).apply(left, stack)`,
затем `translate(-.5,-.5,-.5)`. Проверено по mapped bytecode 1.21.1.
Активная baked-модель запрашивается у ItemRenderer, включая overrides; статические raw model/display transforms
не заменяются магическим расстоянием до контроллера. Дополнительного отдельного raw-item режима в исследованной
ветке рендера этого релиза нет. Кастомные рендереры безопасно пропускаются.

Все три `models/item/*torch.json` реального Minecraft 1.21.1 наследуют `item/generated`.
Текстуры torch/soul_torch имеют непрозрачные X=7,8 начиная с Y=6; redstone_torch — с Y=5.
Поэтому верхний центр модели — `(8,10,8)/16` или `(8,11,8)/16`, до model centering.
Встроенный first-person display в `item/generated` содержит rotation `(0,-90,25)`, translation `(1.13,3.2,1.13)/16`, scale `.68`.
В коде он читается из модели, включая resource pack, а не задаётся константой.

Итог: `worldOrigin + worldRotation * worldScale * (swing * grip * display * centeredTip + calibration)`.
Мировая позиция контроллера уже масштабирована; worldScale применяется только к локальному смещению.
Quaternion из API соответствует controller aim matrix, которую renderer использует после inverse/transpose
(для ортонормальной rotation это та же ориентация).

## Почему нужны внутренние методы

В публичном API этой сборки нет flags валидности трекинга каждой руки и нет готовой item-to-world матрицы.
Через адаптер читаются `ClientDataHolderVR`, `vr.isControllerTracking(int)`, `vr.isHMDTracking()`,
вызываются `VivecraftItemRendering.applyFirstPersonItemTransforms/applyThirdPersonItemTransforms`,
читаются `ClientNetworking.isThirdPersonItems/isThirdPersonItemsCustom`, reverseHands и swingType.
Reflection отсутствует. Никаких внутренних данных не меняется.

В [MCOpenVR](https://github.com/Vivecraft/VivecraftMod/blob/1.21.1-1.3.19/common/src/main/java/org/vivecraft/client_vr/provider/openvr_lwjgl/MCOpenVR.java)
reverseHands меняет входные pose handles **до** наполнения controllerTracking / aim matrices.
Индекс 0 соответствует логической основной руке и в tracking flags, и в `VRPoseImpl`, а не всегда физически правой.
Потеря трекинга отбрасывается независимо на каждую руку; последняя поза не сохраняется для последующей эмиссии.
Из-за этих внутренних методов поддержка версии зафиксирована точно.

## Ванильные частицы

По mapped bytecode 1.21.1 проверены `SmokeParticle`, `BaseAshSmokeParticle`, `RisingParticle`,
`DustParticleOptions`, `ClientLevel.addParticle` и `LevelRenderer.addParticleInternal`.
У Smoke `.1` относится к случайной базовой скорости, а заданная скорость добавляется **после** умножения;
поэтому подаётся `.01`, не `.06`. RisingParticle добавляет свою случайность и смещение позиции.
У красного факела используется готовый `DustParticleOptions.REDSTONE` с RGB `(1,0,0)` и scale 1.
Обычный overload `ClientLevel.addParticle` сохраняет фильтрацию vanilla particle settings;
все используемые типы не обходят лимит. Minimal дополнительно отключается нашим предварительным gate.

## Совместимость Gradle

Артефакты проверены по [Fabric Maven](https://maven.fabricmc.net/) и Modrinth Maven.
Точный Vivecraft JAR имеет manifest `Fabric-Loom-Version: 1.13.469`, Minecraft 1.21.1, Loader 0.16.14.
Loom 1.10.5 отверг его при реальной конфигурации сборки, поэтому проверка не отключалась:
выбран Loom 1.13.6, чьи Gradle module attributes требуют Java 21 и Gradle plugin API 8.14.
Wrapper 8.14.3 и JDK 21 удовлетворяют требованиям; сборка, remap и проверки выполнены этим стеком.
Fabric API 0.116.6+1.21.1 и Loader 0.16.14 существуют и согласованы по metadata.

Modrinth POM Vivecraft не перечисляет его вложенные runtime-библиотеки. Loom удаляет nested JAR при remap;
это подтверждено первым desktop-запуском с `NoClassDefFoundError: CommentedConfig`.
Для `runClient` Gradle добавляет в runtime **существующие библиотеки из оригинального Vivecraft JAR**,
исключая Fabric API modules, уже разрешённые обычной зависимостью. Это не новые installation dependencies,
не копирование исходников и не bundling в наш релиз. `verifyRelease` проверяет отсутствие чужих JAR и классов.

## Дополнения 1.1.0: размер и Mod Menu

Для изменения размера нужен экземпляр созданной частицы. `ClientLevel.addParticle` его не возвращает.
Добавлен узкий `@Invoker` к проверенному методу Minecraft 1.21.1
`LevelRenderer.addParticleInternal(ParticleOptions, boolean, double, double, double, double, double, double): Particle`.
Всегда передаётся `force=false`. Метод сохраняет ванильные фильтры particle settings и дистанции,
а возвращённый экземпляр масштабируется один раз через `Particle.scale(float)`.
Ни существующие мировые частицы, ни чужие вызовы спавна не перехватываются.
Код renderer не заменяется; accessor только вызывает исходный метод.
Если фильтр вернул null, ничего не масштабируется. Debug использует scale 1.

Публичный `Particle.scale` и точная private-сигнатура подтверждены mapped bytecode 1.21.1;
применение accessor и фильтр Minimal проверяются реальным desktop smoke.
Стандартные factories, текстуры, анимация размера, срок жизни и подъём ванильных типов сохранены.
`scale` — линейный размер, поэтому значение 0.5 уменьшает стороны billboard вдвое.

Для Mod Menu проверены официальный артефакт `com.terraformersmc:modmenu:11.0.3`,
его `fabric.mod.json` и sources JAR из [официального Maven](https://maven.terraformersmc.com/releases/com/terraformersmc/modmenu/11.0.3/).
Встроенный API: `ModMenuApi.getModConfigScreenFactory()` возвращает `ConfigScreenFactory<?>`,
чей `create(Screen parent)` создаёт vanilla Screen. [Документация интеграции](https://github.com/TerraformersMC/ModMenu#api).
Зависимость — `modCompileOnly`; runtime добавляется только флагом `-PmodMenuSmoke` для проверки.
В установленном моде Mod Menu необязателен: его API используется только в отдельном `modmenu` entrypoint.
Экран построен на `Screen`, `ContainerObjectSelectionList`, `EditBox` и `Button` Minecraft 1.21.1,
без Cloth Config, YACL или других библиотек GUI. Параметры изменяются в отдельном draft до Save.

## Дополнения 1.2.0: привязанное пламя и свободный дым

Текущий пользовательский запрос заменяет исходное требование свободного движения **огня**:
живые FLAME/SOUL_FIRE_FLAME теперь следуют за кончиком соответствующего факела. SMOKE,
DUST и END_ROD не добавляются в список привязки и продолжают своё обычное движение в мире.

Tick-эмиттер перед выпуском частиц публикует свежий tip каждой логической руки в sink.
После vanilla physics сохраняется маленькое относительное движение пламени; при смене tip
к существующим текущей и предыдущей позициям добавляется одинаковая разность новых/старых координат.
Это устраняет интерполяцию от старого положения руки. `setPos` обновляет также bounding box.
Новый `ParticleAttachmentMixin` добавляет только три явно вызываемых метода-моста к базовому Particle,
без собственных полей на экземплярах и без инъекций в общий tick/render всех частиц.
Меняются только экземпляры, созданные нашим sink и зарегистрированные как FLAME/SOUL_FLAME.

Для плавного следования `WorldRenderEvents.START` вызывает update при наличии живого пламени.
`VRRenderingAPI.getCurrentRenderPass()` должен быть LEFT или RIGHT; один `ClientDataHolderVR.frameIndex`
обрабатывается один раз. В точном релизе `VRRenderer.getRenderPasses()` всегда начинает с LEFT/RIGHT;
GUI, mirror, scope и дополнительные камеры не используются для обновления. Во время render-hook
не вызывается создание частиц и не пополняются частотные таймеры.

Для render-pose берётся его интерполированный `vrdata_world_render.worldScale` и текущий partial tick,
чтобы совпадали масштаб модели и синтетический swing. Сигнатуры полей/методов проверены в 1.3.19 JAR,
а исходники `VRRenderer` и `VRClientAPIImpl` повторно сверены с тегом 1.21.1-1.3.19.
Если нет живого пламени, дополнительные матрицы поз на кадре не вычисляются.

Перед render-обновлением проверяются мир, логический слот, ссылка на ItemStack, тип факела,
жизненный цикл игрока и трекинг. При смене предмета/слота, потере позы, смене мира или отключении эффекта
пламя удаляется; дым не затрагивается. Истёкшие частицы освобождаются, список ограничен 64 на руку
как защита от нестандартного увеличения lifetime сторонним модом.
В desktop smoke настоящий Minecraft Particle проверяет перенос шести координат интерполяции,
bounding box и remove; отдельный контрольный экземпляр дыма остаётся на месте и живым.
