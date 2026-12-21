# Publication materials

## GitHub repository details

**Description**

```text
Controller-tracked torch flames and smoke for Vivecraft VR. Client-side Fabric mod for Minecraft 1.21.1, with Mod Menu settings. Generated with AI assistance.
```

**Topics**

```text
minecraft minecraft-mod fabric fabric-mod vivecraft vr virtual-reality particles torch client-side modmenu java minecraft-1-21-1 ai-assisted
```

Keep the website field empty until the Modrinth page exists; then use its actual URL.

## Modrinth project fields

| Field | Value |
| --- | --- |
| Name | Vivecraft Torch Particles |
| Suggested slug | `vivecraft-torch-particles` (subject to availability) |
| Summary | Controller-tracked torch flames and smoke for Vivecraft VR. Client-side Fabric mod with Mod Menu settings, generated with AI assistance. |
| Categories | Decoration, Utility |
| License | MIT |
| Client environment | Required |
| Server environment | Unsupported |
| Source | https://github.com/Acateel/vivecraft-torch-particles |
| Issues | https://github.com/Acateel/vivecraft-torch-particles/issues |
| Icon | `src/client/resources/assets/vivecraft_torch_particles/icon.png` |

Project fields follow the [Modrinth project schema](https://docs.modrinth.com/api/operations/createproject/).
Upload the existing icon; retain the AI disclosure in the description below.

## Modrinth description

Copy the following section into the project description:

---

**Torch flames and smoke that work with your Vivecraft controllers.**

Vivecraft Torch Particles adds small vanilla-style effects to regular, soul and redstone torches
held in either VR hand. Flames follow the torch as you move, while smoke rises and remains in the world.

- Native Vivecraft controller tracking, including hand rotation and world scale.
- Adjustable particle size, emission limits and torch-tip calibration.
- Optional Mod Menu settings, with helpful tooltips and 12 languages.
- Client-only effects, with no server installation required.

### Requirements and installation

Use **Minecraft Java 1.21.1**, **Java 21**, **Fabric Loader 0.16.14+**,
**Fabric API 0.116.6+1.21.1** and exactly
**[Vivecraft 1.21.1-1.3.19 for Fabric](https://modrinth.com/mod/vivecraft/version/1.21.1-1.3.19-fabric)**.
Place this mod's JAR in your instance's `mods` folder and hold a torch in standing VR mode.
Seated and desktop modes do not emit particles. Other Minecraft and Vivecraft versions are not supported.

Install [Mod Menu 11.0.3](https://modrinth.com/mod/modmenu/version/11.0.3) to configure the mod in game.
You can also edit `config/vivecraft_torch_particles.json` and run `/vrtorch reload`.
Defaults are half-size particles, a shared limit of 8 particles per second and redstone effects enabled.

### Compatibility

This mod adds particles; use a separate mod for dynamic lighting.
Desktop startup checks include Sodium, Sodium Dynamic Lights and Iris.
Compatibility with every shader pack or VR setup is not established.
Disable overlapping held-item particle effects from other mods if necessary.
Custom torch models may require calibration; custom-rendered item models are skipped.

### AI disclosure

**This mod was generated with AI assistance using OpenAI Codex. Its icon was generated with OpenAI's image
generator, and its translations were generated with AI.** Corrections and bug reports are welcome.
The current release has not been tested by the developer on real VR hardware.

Open source under the MIT license. An independent project built for Vivecraft.

---

## Version upload

- Version number: `1.3.0`; suggested channel: **Beta**, pending real-hardware verification.
- Minecraft version: **1.21.1** only; loader: **Fabric** only.
- Primary file: `build/libs/vivecraft-torch-particles-1.3.0.jar`.
- Optional source attachment: `build/libs/vivecraft-torch-particles-1.3.0-sources.jar`.
- Required dependencies: **Fabric API** and the exact **Vivecraft 1.21.1-1.3.19-fabric** release.
- Optional dependency: **Mod Menu**, compatible with Minecraft 1.21.1 (tested: 11.0.3).
- Sodium, Sodium Dynamic Lights and Iris are compatibility targets, not required dependencies.

Use the dependency fields described by the [Modrinth version schema](https://docs.modrinth.com/api/operations/createversion/).
Do not upload development or smoke-test JARs. No project or version has been published by this preparation.

### Version changelog

- Added ten settings translations: German, French, Spanish, Brazilian Portuguese, Simplified Chinese,
  Traditional Chinese, Japanese, Korean, Italian and Polish. English and Russian are retained.
- Added translated tooltips explaining every setting and the Save, Cancel and Reset actions.
- Added source and issue links in the mod metadata.
- Simplified the English README and added explicit AI disclosure.
- Particle behavior and existing configuration values are unchanged from 1.2.0.
