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
        selectTextColors(supportsDarkText = true, primaryColor = lightGray, palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun lightPrimaryColorOverridesAMissingHint() {
    // Spec: mid-luminance light wallpaper without the hint (RGB 204, 211, 219)
    val result =
        selectTextColors(supportsDarkText = false, primaryColor = lightGray, palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
  }

  @Test
  fun clearlyLightPrimaryColorOverridesWithoutTheHint() {
    // Spec: luminance 0.70 or higher, no hint
    val clearlyLight = 0xFFF5F5F0.toInt()
    assertTrue(relativeLuminance(clearlyLight) >= 0.70)
    val result =
        selectTextColors(supportsDarkText = false, primaryColor = clearlyLight, palette = palette)
    assertEquals(palette.dark, result.textColor)
  }

  @Test
  fun darkPrimaryColorKeepsLightText() {
    // Spec: dark wallpaper without the hint (RGB 40, 45, 55)
    val result =
        selectTextColors(supportsDarkText = false, primaryColor = darkGray, palette = palette)
    assertEquals(palette.light, result.textColor)
    assertFalse(result.useDarkBars)
  }

  @Test
  fun saturatedMidLuminancePrimaryOverridesWithoutTheHint() {
    // Spec: saturated mid-luminance primary still gets dark text (RGB 230, 200, 120)
    val result =
        selectTextColors(supportsDarkText = false, primaryColor = saturatedLight, palette = palette)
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
            primaryColor = saturatedOrange,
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
        selectTextColors(supportsDarkText = false, primaryColor = lightGray, palette = palette)
    assertEquals(withHint.useDarkBars, overridden.useDarkBars)
    assertTrue(overridden.useDarkBars)
  }

  @Test
  fun grayGradientPrimaryOverridesWithoutTheHint() {
    // Spec: gray gradient whose primary sits just below any fixed lightness gate
    // (RGB 183, 194, 203 — the on-device failing case in
    // screenshots/Screenshot_20261130-110454.png)
    val result =
        selectTextColors(supportsDarkText = false, primaryColor = grayGradient, palette = palette)
    assertEquals(palette.dark, result.textColor)
    assertTrue(result.useDarkBars)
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
