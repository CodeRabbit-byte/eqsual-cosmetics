# eqsual Cosmetics 2.0

Client-side Fabric mod for **Minecraft Java 1.21.11**: wear custom 3D cosmetics, browse them in a
premium-style menu, and switch between UI themes.

## Cosmetics (60)
Every cosmetic starts unequipped. Each of the five slots holds one cosmetic and slots are independent.

| Slot | Count | Cosmetics |
|---|---|---|
| Head | 30 | **OG 16:** Santa Hat, Royal Crown, Golden Crown, Fire Crown, Snowflake Crown, Reindeer Antlers, Pumpkin Head, Witch Hat, Devil Horns, Bunny Ears, Flower Crown, Halo, Viking Helmet, Top Hat, Winter Beanie, Party Hat. **Plus:** Cat Ears, Cardboard Bag Mask (GTA-style paper bag). **New:** Frog Hat, Shark Hat, Bear Ears, Cat Hair Bow, Large Pink Bow, Headphones, Flower Hair Clips, Devil Hair Clips, Angel Halo, Mini Crown, Earflap Beanie, Cardboard Face Mask |
| Back | 6 | Cat Tail, Angel Wings, Devil Wings, Small Backpack, Teddy Bear Backpack, Shoulder Dragon |
| Floating | 5 | Floating Hearts, Floating Stars, Floating Butterflies, Mini Floating Ghost, Floating Cherry Blossoms |
| Shoulder | 5 | Mini Cat, Mini Dog, Mini Dragon, Mini Ghost, Mini Teddy Bear |
| Cape | 14 | Pink Hearts, Blue Stars, Cute Clouds, Strawberry, Cherry Blossom, Black Cat, Orange Cat, White Cat, Corgi, Shiba Inu, Golden Retriever, Panda, Fox, Bunny |

The original cosmetics are unchanged. The new Winter Beanie / Halo / Cardboard Bag Mask requests are separate
designs with their own names (Earflap Beanie, Angel Halo, Cardboard Face Mask) so nothing existing was replaced.
Preview of every icon: `docs/cosmetics_overview.png`.

Motion: wings flap, tails and dragon tails sway (more when you walk), capes swing, backpacks bounce, hearts/stars/
butterflies/blossoms/ghost orbit and bob, butterfly wings flutter, halo sparkles bob. Capes, wings, backpacks and
shoulder pets are attached to the torso, so they follow sneaking.

## Using it
- **K** opens the menu (rebind under Controls > eqsual Cosmetics).
- Sidebar: Home, All Cosmetics, Head, Back, Floating, Shoulder, Capes, Favorites, Settings.
- Click a card to select and try it on in the large 3D preview (hovering previews too). Equip with the card's
  chip, the Equip button or double-click; remove with Remove. Star a card to favorite it.
- Selected cosmetics get **Customize** sliders: size, height, and animation on/off (saved per cosmetic).
- Home shows what you are wearing per slot, with Random outfit and Clear all.
- Everything is saved in `config/eqsual_cosmetics.json` (equipped per slot, favorites, customization, theme).

## Themes (Settings > Theme)
- **Hello Kitty** (pink/white, rounded, original kitty-inspired logo, bows, hearts, paws)
- **Classic** (dark gray, white, red; flat and minimal)
- **Midnight** (the earlier black/white/light-blue look)
The *Hello Kitty Theme: ON/OFF* toggle flips between Hello Kitty and your last other theme. A switch restyles the
whole interface on the next frame and is saved across restarts.

## Building
No wrapper is bundled. Either:
- **GitHub:** push this folder to a repo; the *build* workflow produces the jar under Actions > latest run >
  Artifacts (`eqsual-cosmetics`), or
- **Local:** JDK 21 + Gradle 9+, run `gradle build`; use the jar in `build/libs/` without `-sources`. Put it in
  `mods/` with Fabric API.
Confirm the version lines in `gradle.properties` against https://fabricmc.net/develop/ for 1.21.11.

## Project layout
| Package | Responsibility |
|---|---|
| `cosmetic/` | model system: JSON definitions, slots, nested `ModelPart` builder, animation, registry, categories |
| `render/` | rendering system: feature renderer that attaches every slot to the player |
| `gui/` | menu system: screen, theme palette, rounded drawing helpers, themed widgets |
| `state/` | equipped/preview state and persistent config |
| `input/` | keybind |
| `tools/` | texture system: `generate_assets.py` + `cosmetics_v2.py` generate geometry JSON, textures and icons |

## Adding a cosmetic (no Java changes)
Add `assets/<namespace>/cosmetics/<id>.json` plus `textures/cosmetic/<id>.png` and `textures/icon/<id>.png`
(or define it with `cos(...)` in `tools/` and run `python3 tools/generate_assets.py`). Fields: `name`, `slot`
(head/back/floating/shoulder/cape), `category`, `order`, `tags`, `fullbright`, `motion` (none/cape/bounce) and
`parts`. A part is a box (`origin`, `size`, `uv`, optional `inflate`/`pivot`/`rotation`) or an `empty` pivot, can
have a `parent` (child pivots/origins are relative) and an `anim` (`rot`, `spin`, `bob`, `orbit`).
Resource packs can ship the same files.

## Known limits / honest notes
- **Compiles, builds on GitHub, and starts:** a test client loaded all 60 cosmetics with no errors. Not yet checked
  by eye in a world. Fixes needed for 1.21.11 (yarn build.4): `OrderedRenderCommandQueue` moved to `render.command`,
  `RenderLayers.entityCutoutNoCull`, `PositionedSoundInstance.ui`, `ModelPart.setOrigin` (was `setPivot`), and
  `ThemedButton` draws in `drawIcon` (`renderWidget` is final now) and spells out `net.minecraft.text.Text`
  (`ButtonWidget` has its own nested `Text` class). Version-sensitive spots: `render/*`, `gui/*` and
  `cosmetic/CosmeticModelBuilder`.
- Rendering is client-side: only you see your cosmetics. `CosmeticState` is the hook for future multiplayer sync.
- Orbiting items that "face outward" use a yaw sign convention that may look mirrored; flip the sign in
  `CosmeticAnimator` (orbit case) if so.
