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
