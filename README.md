# eqsual Cosmetics

Client-side Fabric mod for **Minecraft Java 1.21.11** that lets you wear custom 3D cosmetics.

## Cosmetics
**OG 16** — Santa Hat, Royal Crown, Golden Crown, Fire Crown, Snowflake Crown, Reindeer Antlers,
Pumpkin Head, Witch Hat, Devil Horns, Bunny Ears, Flower Crown, Halo, Viking Helmet, Top Hat,
Winter Beanie, Party Hat.
**Additional** — Cat Ears, Cardboard Bag Mask (two real see-through eye holes).

Preview of every icon: `docs/cosmetics_overview.png`.

## Using it
- Press **K** (rebindable under Controls > eqsual Cosmetics) to open the menu.
- **Nothing is equipped by default.** Click a cosmetic to select and try it on in the preview
  (hovering previews too), then **Equip** (or double-click). **Unequip** removes it.
- Filter by category (All, OG 16, Crowns, Hats, Seasonal, Animal, Fantasy, Masks) or search by name,
  category or tag (e.g. "christmas", "cute").
- Your choice is saved in `config/eqsual_cosmetics.json`.
- Visible in third person (F5) and in the menu preview. Rendering is client-side, so right now only
  you see your cosmetic; `CosmeticState` is the hook where multiplayer sync would plug in.

## Building
No wrapper is bundled. Either:
- **GitHub:** push this folder to a repo; the *build* workflow produces the jar under
  Actions > latest run > Artifacts (`eqsual-cosmetics`), or
- **Local:** install JDK 21 + Gradle 9+, run `gradle build`; jar is in `build/libs/`
  (use the one without `-sources`). Drop it in `mods/` with Fabric API.

Before building, confirm the version lines in `gradle.properties` against https://fabricmc.net/develop/
for 1.21.11 (yarn build, loader, Fabric API, Loom).

## Project layout
| Package | Responsibility |
|---|---|
| `cosmetic/` | **model system**: JSON definitions, `ModelPart` builder, registry, categories, reload listener |
| `render/` | **rendering system**: head-attached feature renderer on the player |
| `gui/` | **menu system**: screen + theme |
| `state/` | equipped/preview state and config persistence |
| `input/` | keybind |
| `tools/generate_assets.py` | **texture system**: generates geometry JSON, textures, icons |

## Adding a cosmetic (no Java changes)
1. Add `assets/<namespace>/cosmetics/<id>.json`:
   ```json
   {"name":"My Hat","category":"hats","order":19,"tags":["custom"],"texture_size":[64,64],
    "parts":[{"name":"top","origin":[-4,-12,-4],"size":[8,4,8],"uv":[0,0]}]}
   ```
   Units are head-model pixels, origin at the neck, Y down (head top = -8, hat layer = -8.5).
   Optional per part: `inflate`, `pivot`, `rotation` (degrees). Optional per cosmetic:
   `og`, `fullbright`, `texture`, `icon`.
2. Add `textures/cosmetic/<id>.png` (standard Minecraft box UV layout) and `textures/icon/<id>.png` (32x32).
3. Or define it with `cos(...)` in `tools/generate_assets.py` and run `python3 tools/generate_assets.py`,
   which produces all three files. Resource packs can ship the same files to add cosmetics too.

## Known limits / honest notes
- **Compiles and builds on GitHub; not yet tested in-game.** The first build needed four 1.21.11 name
  fixes (`OrderedRenderCommandQueue` moved to `render.command`, `RenderLayers.entityCutoutNoCull`,
  `PositionedSoundInstance.ui`, `DrawContext.drawStrokedRectangle`). Version-sensitive code stays isolated in
  `render/CosmeticFeatureRenderer`, `render/CosmeticRendering`, `render/LocalPlayerResolver` and
  `gui/CosmeticMenuScreen`.
- Textures follow vanilla's 1 texel per unit box UV, which is the Minecraft-compatible look.
