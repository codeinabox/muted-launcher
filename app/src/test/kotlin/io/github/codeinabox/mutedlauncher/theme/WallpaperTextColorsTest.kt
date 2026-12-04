package io.github.codeinabox.mutedlauncher.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperTextColorsTest {
  private val palette = PaletteTones(light = 0xFFD7E3FF.toInt(), dark = 0xFF001B3E.toInt())

  // Colors pinned by the wallpaper-text-polarity spec scenarios.
  private val lightGray = 0xFFCCD3DB.toInt() // RGB (204, 211, 219), luminance ≈ 0.65
  private val darkGray = 0xFF282D37.toInt() // RGB (40, 45, 55)
  private val saturatedLight = 0xFFE6C878.toInt() // RGB (230, 200, 120), luminance ≈ 0.59
  private val saturatedOrange = 0xFFBE6A.toInt() // RGB (255, 190, 106), luminance ≈ 0.59
  private val grayGradient = 0xFFB7C2CB.toInt() // RGB (183, 194, 203), luminance ≈ 0.53
  private val darkSlateDarkest = 0xFF464E53.toInt() // RGB (70, 78, 83), luminance ≈ 0.07
  private val darkSlatePrimary = 0xFF677D8C.toInt() // RGB (103, 125, 140), luminance ≈ 0.19

  // Unfaithful-report cases from the Doodle sweep (design.md D2 revision 4).
  private val creamPrimary = 0xFFF5EFE2.toInt() // RGB (245, 239, 226), luminance ≈ 0.86
  private val blueGradientPrimary = 0xFF96AFC8.toInt() // RGB (150, 175, 200), luminance ≈ 0.41
  private val nearBlackDetail = 0xFF28221E.toInt() // RGB (40, 34, 30), luminance ≈ 0.02

  @Test
  fun reportSpreadMaxIsPinned() {
    assertEquals(0.25, REPORT_SPREAD_MAX, 0.0)
  }

  @Test
  fun luminanceSpreadMeasuresTheReportedSet() {
    assertEquals(0.0, luminanceSpread(listOf(lightGray)), 0.0)
    val spread = luminanceSpread(listOf(darkSlatePrimary, darkSlateDarkest))
    assertEquals(
        relativeLuminance(darkSlatePrimary) - relativeLuminance(darkSlateDarkest),
        spread,
        0.0,
    )
    assertTrue(spread < REPORT_SPREAD_MAX) // the dark slate report is coherent
  }

  @Test
  fun selfContradictoryLightReportDefersToThePrimary() {
    // Spec: near-white primary + near-black tertiary (the cream abstract / white wall case in
    // Latest/Screenshot_20261203-092021.png and Latest/Screenshot_20261203-084723.png)
    assertTrue(luminanceSpread(listOf(creamPrimary, nearBlackDetail)) > REPORT_SPREAD_MAX)
    val result =
        selectTextColors(
            supportsDarkText = false,
            reportedColors = listOf(creamPrimary, nearBlackDetail),
            palette = palette,
        )
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun wideSpreadConflictOnMidLightPrimaryDefersToThePrimary() {
    // Spec: mid-light primary + near-black tertiary (the light-blue-gradient case in
    // Latest/Screenshot_20261203-081910.png)
    assertTrue(luminanceSpread(listOf(blueGradientPrimary, nearBlackDetail)) > REPORT_SPREAD_MAX)
    val result =
        selectTextColors(
            supportsDarkText = false,
            reportedColors = listOf(blueGradientPrimary, nearBlackDetail),
            palette = palette,
        )
    assertEquals(palette.dark, result.textColor)
  }

  @Test
  fun coherentConflictingReportKeepsTheMinimaxWinner() {
    // The dark slate report conflicts (primary alone would say dark text) but is coherent,
    // so the minimax winner (light text) stands — pinned by darkSlateGradientPicksLightText.
    val minimaxLight =
        selectTextColors(
            supportsDarkText = false,
            reportedColors = listOf(darkSlatePrimary, darkSlateDarkest),
            palette = palette,
        )
    assertEquals(palette.light, minimaxLight.textColor)
    assertFalse(minimaxLight.useDarkBars)
  }

  @Test
  fun darkTextHintUsesDarkTone() {
    val result = selectTextColors(supportsDarkText = true, palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun noDarkTextHintUsesLightTone() {
    val result = selectTextColors(supportsDarkText = false, palette = palette)
    assertEquals(palette.light, result.textColor)
    assertFalse(result.useDarkBars)
  }

  @Test
  fun nullHintsUseNeutralLightEvenWithPalette() {
    val result = selectTextColors(supportsDarkText = null, palette = palette)
    assertEquals(NeutralTones.light, result.textColor)
    assertFalse(result.useDarkBars)
  }

  @Test
  fun nullHintsAndNoPaletteUseNeutralLight() {
    val result = selectTextColors(supportsDarkText = null, palette = null)
    assertEquals(NeutralTones.light, result.textColor)
    assertFalse(result.useDarkBars)
  }

  @Test
  fun noPaletteWithDarkHintUsesNeutralDark() {
    val result = selectTextColors(supportsDarkText = true, palette = null)
    assertEquals(NeutralTones.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun noPaletteWithoutDarkHintUsesNeutralLight() {
    val result = selectTextColors(supportsDarkText = false, palette = null)
    assertEquals(NeutralTones.light, result.textColor)
    assertFalse(result.useDarkBars)
  }

  @Test
  fun hintWinsEvenWhenThePrimaryColorIsClearlyLight() {
    val result =
        selectTextColors(supportsDarkText = true, reportedColors = listOf(lightGray), palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun lightPrimaryColorOverridesAMissingHint() {
    // Spec: mid-luminance light wallpaper without the hint (RGB 204, 211, 219)
    val result =
        selectTextColors(supportsDarkText = false, reportedColors = listOf(lightGray), palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun clearlyLightPrimaryColorOverridesWithoutTheHint() {
    // Spec: luminance 0.70 or higher, no hint
    val clearlyLight = 0xFFF5F5F0.toInt()
    assertTrue(relativeLuminance(clearlyLight) >= 0.70)
    val result =
        selectTextColors(supportsDarkText = false, reportedColors = listOf(clearlyLight), palette = palette)
    assertEquals(palette.dark, result.textColor)
  }

  @Test
  fun darkPrimaryColorKeepsLightText() {
    // Spec: dark wallpaper without the hint (RGB 40, 45, 55)
    val result =
        selectTextColors(supportsDarkText = false, reportedColors = listOf(darkGray), palette = palette)
    assertEquals(palette.light, result.textColor)
    assertFalse(result.useDarkBars)
  }

  @Test
  fun saturatedMidLuminancePrimaryOverridesWithoutTheHint() {
    // Spec: saturated mid-luminance primary still gets dark text (RGB 230, 200, 120)
    val result =
        selectTextColors(supportsDarkText = false, reportedColors = listOf(saturatedLight), palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun saturatedOrangePrimaryOverridesWithoutTheHint() {
    // Spec: saturated mid-luminance primary still gets dark text
    // (RGB 255, 190, 106 — the on-device failing case in
    // screenshots/Screenshot_20261129-104246.png)
    val result =
        selectTextColors(
            supportsDarkText = false,
            reportedColors = listOf(saturatedOrange),
            palette = palette,
        )
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun overrideFlipsTheOutlinePolarity() {
    // Spec: outline polarity follows the selected tone, not the raw hint
    val withHint = selectTextColors(supportsDarkText = true, palette = palette)
    val overridden =
        selectTextColors(supportsDarkText = false, reportedColors = listOf(lightGray), palette = palette)
    assertEquals(withHint.useDarkBars, overridden.useDarkBars)
    assertTrue(overridden.useDarkBars)
  }

  @Test
  fun grayGradientPrimaryOverridesWithoutTheHint() {
    // Spec: gray gradient whose primary sits just below any fixed lightness gate
    // (RGB 183, 194, 203 — the on-device failing case in
    // screenshots/Screenshot_20261130-110454.png)
    val result =
        selectTextColors(supportsDarkText = false, reportedColors = listOf(grayGradient), palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun darkSlateGradientPicksLightText() { // see also coherentConflictingReportKeepsTheMinimaxWinner
    // Spec: dark gradient whose reported colors straddle the tone crossover
    // (the on-device failing case in screenshots/Screenshot_20261130-162955.png, where dark text
    // measured ≈ 2:1 against most of the background and light text ≈ 6.6–8.5:1)
    val result =
        selectTextColors(
            supportsDarkText = false,
            reportedColors = listOf(darkSlatePrimary, darkSlateDarkest),
            palette = palette,
        )
    assertEquals(palette.light, result.textColor)
    assertFalse(result.useDarkBars)
  }

  @Test
  fun singleColorListMatchesThePrimaryOnlyComparison() {
    // Spec: null secondary/tertiary colors reduce to the primary comparison
    val single =
        selectTextColors(
            supportsDarkText = false,
            reportedColors = listOf(lightGray),
            palette = palette,
        )
    val withDuplication =
        selectTextColors(
            supportsDarkText = false,
            reportedColors = listOf(lightGray, lightGray),
            palette = palette,
        )
    assertEquals(single.textColor, withDuplication.textColor)
    assertEquals(single.useDarkBars, withDuplication.useDarkBars)
  }

  @Test
  fun contrastRatioFollowsTheWcagFormula() {
    assertEquals(21.0, contrastRatio(1.0, 0.0), 0.0)
    assertEquals(1.0, contrastRatio(0.5, 0.5), 0.0)
    // The gray gradient primary: dark tone contrast must beat light tone contrast.
    val grayLuma = relativeLuminance(grayGradient)
    assertTrue(
        contrastRatio(grayLuma, relativeLuminance(palette.dark)) >
            contrastRatio(grayLuma, relativeLuminance(palette.light))
    )
    // The dark slate gradient: light tone's worst case must beat dark tone's.
    val slateLightMinimum =
        contrastRatio(relativeLuminance(darkSlateDarkest), relativeLuminance(palette.light))
    val slateDarkMinimum =
        contrastRatio(relativeLuminance(darkSlatePrimary), relativeLuminance(palette.dark))
    assertTrue(slateLightMinimum > slateDarkMinimum)
  }

  @Test
  fun relativeLuminanceMatchesTheSystemFormula() {
    assertEquals(0.0, relativeLuminance(0xFF000000.toInt()), 0.0)
    assertEquals(1.0, relativeLuminance(0xFFFFFFFF.toInt()), 0.0)
    // WCAG luminance of RGB (204, 211, 219) measures 0.6454 (design.md cites the wallpaper's
    // mean of ~0.655; the primary color alone is slightly darker).
    assertEquals(0.6454, relativeLuminance(lightGray), 0.0005)
  }
}
