# Vivecraft Torch Particles

<img src="src/client/resources/assets/vivecraft_torch_particles/icon.png" alt="Vivecraft Torch Particles icon" width="128" height="128">

Torch flames and smoke at your VR controllers, with native Vivecraft tracking.
A client-side Fabric mod for **Minecraft Java 1.21.1**.

- Supports regular, soul and redstone torches in either hand.
- Flames follow the torch as you move; released smoke stays in the world.
- Small particles, configurable emission limits and per-hand calibration.
- Optional Mod Menu settings with tooltips and 12 languages.

## Installation

Requires **Java 21**, **Fabric Loader 0.16.14+**, **Fabric API 0.116.6+1.21.1** and
**[Vivecraft 1.21.1-1.3.19 (Fabric)](https://modrinth.com/mod/vivecraft/version/1.21.1-1.3.19-fabric)**.
Other Minecraft or Vivecraft versions are not currently supported.

1. Install the required mods in a Fabric 1.21.1 instance.
2. Put `vivecraft-torch-particles-1.3.0.jar` in its `mods` folder. Remove any older copy.
3. Optionally install [Mod Menu 11.0.3](https://modrinth.com/mod/modmenu/version/11.0.3) for in-game settings.
4. Start Vivecraft in standing VR mode and hold a torch. Seated mode and desktop mode do not emit particles.

Install on the client only. Dynamic lighting is provided by a separate mod such as
[Sodium Dynamic Lights](https://modrinth.com/mod/sodium-dynamic-lights).
Sodium, Sodium Dynamic Lights and Iris have passed desktop startup checks; this does not establish
compatibility with every shader pack or VR setup. If another mod adds held-item particles, disable its overlapping effect.

## Settings

Open **Mods → Vivecraft Torch Particles → Configure**, or edit
`config/vivecraft_torch_particles.json` and run `/vrtorch reload`.
Hover over controls for short explanations. Save applies changes immediately; Cancel discards them.
Reset restores every default, including hand calibration, after saving.

Defaults: **50% particle size**, **8 particles/second shared between both hands**, redstone effects enabled.
Existing saved settings are preserved when upgrading. Individual emission rates are subject to the shared limit
and Minecraft's particle setting. See [config.example.json](config.example.json) for all settings.

| Command | Action |
| --- | --- |
| `/vrtorch status` | Show VR state, settings and emission counters |
| `/vrtorch toggle` | Enable or disable particles |
| `/vrtorch reload` | Reload the configuration file |
| `/vrtorch debug` | Toggle torch-tip markers for calibration |

Calibration uses controller-local axes: **+X right, +Y up, −Z forward**.
Try adjustments of `0.01` blocks. Torch sections adjust that torch type; hand sections adjust only that hand.
Custom resource-pack models may need calibration; models with a custom renderer are skipped.

The settings screen follows Minecraft's language: English, Russian, German, French, Spanish,
Brazilian Portuguese, Simplified Chinese, Traditional Chinese, Japanese, Korean, Italian and Polish.

## Build and test

```sh
./gradlew clean build
./gradlew test
```

Windows: use `gradlew.bat`. The wrapper selects Java 21 for Gradle and can download it when necessary.
The first build needs internet access. Install the regular JAR from `build/libs/`; `-sources.jar` is for development.
For a desktop settings check: `./gradlew runClient -PsmokeTest -PmodMenuSmoke`.
Automated desktop checks do not replace testing on real VR hardware.

## Credits and license

**This mod was generated with AI assistance (OpenAI Codex). The icon was generated with OpenAI's image generator,
and the translations were generated with AI.** Translation corrections and bug reports are welcome.
The current release has not been tested by the developer on real VR hardware.

Licensed under [MIT](LICENSE). Built for [Vivecraft](https://vivecraft.org/); this is an independent project.
