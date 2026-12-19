# Licenses

## Application source

AuroraCut application source code is distributed under the MIT License unless a file or directory states otherwise. See LICENSE.

## Third-party runtime dependencies

The initial Android foundation uses the following dependencies. Confirm transitive notices and generate a complete notices bundle before release.

| Dependency | Upstream license |
|---|---|
| AndroidX / Jetpack Compose / Media3 / Room | Apache License 2.0 |
| Kotlin / kotlinx.coroutines | Apache License 2.0 |
| Dagger / Hilt | Apache License 2.0 |
| JUnit | Eclipse Public License 1.0 |

## Creative assets

No third-party music, font, LUT, shader, sticker, transition or template assets are bundled in the initial scaffold. The project will only ship creative content after provenance and license verification.

Every asset must be itemized in ASSETS.md. Music requires per-track attribution and evidence that redistribution and the intended use are permitted. Do not infer that a track is CC0 or royalty-free from its download page title; verify the exact license terms and retain proof at acquisition time.

### Stage 1 illustrations and icons

| Assets | Creator and original source | License |
|---|---|---|
| Adaptive launcher artwork | Codex for Luxeror, AuroraCut `res/drawable/ic_raven.xml` and `res/mipmap-anydpi-v26/ic_launcher.xml` | [MIT](LICENSE) |
| Forest backdrop, palette and check mark | Codex for Luxeror, AuroraCut `ui/theme/WorldScene.kt`, `AccentWorld.kt`, `WorldsScreen.kt` | [MIT](LICENSE) |
| MOROK, NAV, YAV, PRAV, MARA, VELES, PERUN, KUPALA, KALINOV, CHERNOBOG, YAGA, KOSCHEI, BLIZZARD, FOREST, VIY and BELOBOG | Codex for Luxeror, AuroraCut `ui/theme/WorldSeals.kt` | [MIT](LICENSE) |

The [asset register](ASSETS.md#stage-1-artwork) links each item to its source. Preserve the MIT copyright and permission notice. Android supplies the fonts through system families, with no bundled font files.
