# AuroraCut asset registry

Only original assets or assets with a verified compatible license may ship. Every binary asset must have an entry here with author, exact source, license, attribution requirements and checksum where practical.

## Initial repository state

No third-party media, fonts, LUTs, music, sound effects, shaders or template binaries are shipped yet. Empty folders and fake files are not counted as content.

## Planned asset areas

| Directory | Planned content | Gate before inclusion |
|---|---|---|
| assets/slavic/ornaments | Original SVG / Compose Path ornament set | Visual review and originality check |
| assets/slavic/fonts | Cyrillic display and title fonts | Glyph coverage + SIL OFL / compatible license |
| assets/slavic/sfx | Original or CC0 UI sounds | License evidence and loudness check |
| assets/slavic/music | CC0 / compatible royalty-free tracks | Per-track license and source URL |
| assets/slavic/shaders | Original GLSL effects | Device performance test and source comments |
| assets/slavic/templates | Real montage templates | Valid effect graph, fonts, rhythm metadata |
| assets/slavic/stickers | Original sticker packs | Source file and license record |

## Asset entry format

For each shipped asset, record:
- Asset file and pack name
- Author / creator
- Original source URL or Original AuroraCut
- Exact license and license URL
- Required attribution
- Modifications made
- Runtime usage and fallback, if applicable

## Stage 1 artwork

All entries in this section were drawn for AuroraCut by Codex for Luxeror in 2026. Source is the original code in this repository. License for each item is [MIT](LICENSE). Retain the copyright and permission notice on redistribution. No imported artwork, font data, network requests or image decoders are required.

| Asset | Path or declaration | Usage |
|---|---|---|
| Raven on a red disc | [ic_raven.xml](app/src/main/res/drawable/ic_raven.xml), [ic_launcher.xml](app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml) | Adaptive launcher icon over black |
| Moon, hills, mist and pines | [WorldScene.kt](app/src/main/java/com/luxeron/auroracut/ui/theme/WorldScene.kt) | Common landscape rendered with Compose |
| Theme swatch and check | [WorldsScreen.kt](app/src/main/java/com/luxeron/auroracut/ui/theme/WorldsScreen.kt) | Selection indicator, supplemented by an accessibility state |

The following original works share the same source file, [WorldSeals.kt](app/src/main/java/com/luxeron/auroracut/ui/theme/WorldSeals.kt). Each declaration contains three paths for the theme picker and library cover. Palettes are defined in [AccentWorld.kt](app/src/main/java/com/luxeron/auroracut/ui/theme/AccentWorld.kt).

| Declaration | Artwork | Declaration | Artwork |
|---|---|---|---|
| MOROK | Raven and dripping red paint | NAV | Sailboat and wandering lights |
| YAV | Stag in dawn light | PRAV | Silver mountain pass |
| MARA | Crescent between thorns | VELES | Forest lantern |
| PERUN | Lightning over the valley | KUPALA | Bonfire |
| KALINOV | Arched bridge | CHERNOBOG | Howling wolf |
| YAGA | Hut on stilts | KOSCHEI | Iron crown |
| BLIZZARD | Windswept mountain slopes | FOREST | Black pines |
| VIY | Carved eye | BELOBOG | Sunbird in flight |
