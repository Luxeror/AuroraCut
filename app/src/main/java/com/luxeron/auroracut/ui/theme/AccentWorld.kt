package com.luxeron.auroracut.ui.theme

import androidx.annotation.StringRes
import com.luxeron.auroracut.R

/**
 * The first three inks belong to the artwork. Use the lighter accent for
 * interactive controls and labels. Names, unlike ordinals, persist across releases.
 */
enum class AccentWorld(
    @param:StringRes val label: Int,
    val primaryHex: Long,
    val secondaryHex: Long,
    val highlightHex: Long,
    val accentHex: Long
) {
    MOROK(R.string.world_morok, 0xFF8B0000, 0xFFB3121A, 0xFFE01B24, 0xFFFF655F),
    NAV(R.string.world_nav, 0xFF2B3A4A, 0xFF536A7B, 0xFFC9D3D6, 0xFF95BAF8),
    YAV(R.string.world_yav, 0xFFA8832E, 0xFFC49A45, 0xFFE8DCC4, 0xFFFFC864),
    PRAV(R.string.world_prav, 0xFFAAB5BC, 0xFFD4DDE0, 0xFFFFFFFF, 0xFFEAF2FF),
    MARA(R.string.world_mara, 0xFF731339, 0xFFC42760, 0xFFFF6796, 0xFFFF8EAE),
    VELES(R.string.world_veles, 0xFF004D40, 0xFF188969, 0xFF85EAB9, 0xFF73E9BA),
    PERUN(R.string.world_perun, 0xFF301577, 0xFF6036C6, 0xFFB98CFF, 0xFFC5A6FF),
    KUPALA(R.string.world_kupala, 0xFF872507, 0xFFDC4515, 0xFFFFBE4E, 0xFFFF9658),
    KALINOV(R.string.world_kalinov, 0xFF632334, 0xFFA8423A, 0xFFFF926B, 0xFFFFA18C),
    CHERNOBOG(R.string.world_chernobog, 0xFF493847, 0xFF876774, 0xFFF9E5BB, 0xFFE2B5CE),
    YAGA(R.string.world_yaga, 0xFF435318, 0xFF748825, 0xFFD2EE73, 0xFFC1E571),
    KOSCHEI(R.string.world_koschei, 0xFF623B17, 0xFFAF784B, 0xFFF1CA8C, 0xFFDFAE80),
    BLIZZARD(R.string.world_blizzard, 0xFF0A435D, 0xFF107DA2, 0xFFBEFCFF, 0xFF6ADDFF),
    FOREST(R.string.world_forest, 0xFF153936, 0xFF327076, 0xFF74DECF, 0xFF68DDDA),
    VIY(R.string.world_viy, 0xFF63145B, 0xFF983684, 0xFFFF96F0, 0xFFEA99EC),
    BELOBOG(R.string.world_belobog, 0xFF904F45, 0xFFCC9382, 0xFFFFEBD3, 0xFFFFD1AF)
}
