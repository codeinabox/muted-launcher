package io.github.codeinabox.mutedlauncher.theme

import kotlin.math.pow

data class PaletteTones(val light: Int, val dark: Int)

data class TextColors(val textColor: Int, val useDarkBars: Boolean)

val NeutralTones = PaletteTones(light = 0xFFF2F2F2.toInt(), dark = 0xFF1A1A1A.toInt())

/** sRGB linearization and luminance weights per the WCAG 2.x relative-luminance formula. */
private const val SRGB_LINEARIZATION_THRESHOLD = 0.03928
private const val SRGB_LINEARIZATION_DIVISOR = 12.92
private const val SRGB_LINEARIZATION_OFFSET = 0.055
private const val SRGB_LINEARIZATION_SCALE = 1.055
private const val SRGB_LINEARIZATION_GAMMA = 2.4
private const val LUMINANCE_RED_WEIGHT = 0.2126
private const val LUMINANCE_GREEN_WEIGHT = 0.7152
private const val LUMINANCE_BLUE_WEIGHT = 0.0722

/** Additive offset in the WCAG 2.x contrast-ratio formula, applied to both luminances. */
private const val WCAG_CONTRAST_OFFSET = 0.05

/**
 * Maximum relative-luminance spread across the reported colors for the report to count as coherent
 * (pinned by a test in `WallpaperTextColorsTest` so accidental retuning fails loudly). Beyond this
 * spread the report is self-contradictory — no single tone can satisfy both a light primary and a
 * near-black tertiary — and the primary-only verdict wins (see design.md D2 revision 4).
 */
internal const val REPORT_SPREAD_MAX = 0.25

/**
 * WCAG relative luminance of an ARGB color (sRGB channels linearized, matching the system's hint
 * math).
 */
fun relativeLuminance(argb: Int): Double {
  fun linear(channel: Int): Double {
    val c = channel / 255.0
    return if (c <= SRGB_LINEARIZATION_THRESHOLD) c / SRGB_LINEARIZATION_DIVISOR
    else ((c + SRGB_LINEARIZATION_OFFSET) / SRGB_LINEARIZATION_SCALE).pow(SRGB_LINEARIZATION_GAMMA)
  }
  val r = linear(argb shr 16 and 0xFF)
  val g = linear(argb shr 8 and 0xFF)
  val b = linear(argb and 0xFF)
  return LUMINANCE_RED_WEIGHT * r + LUMINANCE_GREEN_WEIGHT * g + LUMINANCE_BLUE_WEIGHT * b
}

/** WCAG contrast ratio for two relative luminances (lighter over darker, +0.05 offset). */
internal fun contrastRatio(lumaA: Double, lumaB: Double): Double {
  val lighter = maxOf(lumaA, lumaB)
  val darker = minOf(lumaA, lumaB)
  return (lighter + WCAG_CONTRAST_OFFSET) / (darker + WCAG_CONTRAST_OFFSET)
}

/** Spread (max − min) of the reported colors' relative luminances. */
internal fun luminanceSpread(reportedColors: List<Int>): Double {
  var min = Double.MAX_VALUE
  var max = -Double.MAX_VALUE
  for (color in reportedColors) {
    val luma = relativeLuminance(color)
    min = minOf(min, luma)
    max = maxOf(max, luma)
  }
  return max - min
}

/**
 * True when the dark tone's worst-case (minimum) contrast across the reported colors is at least
 * the light tone's (ties resolve to dark text, per the wallpaper-text-polarity spec).
 */
private fun darkToneContrastsAtLeastAsWell(reportedColors: List<Int>, tones: PaletteTones): Boolean {
  val darkLuma = relativeLuminance(tones.dark)
  val lightLuma = relativeLuminance(tones.light)
  var darkMinimum = Double.MAX_VALUE
  var lightMinimum = Double.MAX_VALUE
  for (color in reportedColors) {
    val backgroundLuma = relativeLuminance(color)
    darkMinimum = minOf(darkMinimum, contrastRatio(backgroundLuma, darkLuma))
    lightMinimum = minOf(lightMinimum, contrastRatio(backgroundLuma, lightLuma))
  }
  return darkMinimum >= lightMinimum
}

/**
 * @param supportsDarkText the wallpaper's dark-text hint, or null when the system reports no
 *   wallpaper colours
 * @param reportedColors the wallpaper's non-null reported colours (primary, secondary, tertiary;
 *   primary first, empty when the system reports no colours)
 * @param palette accent tones from the system palette, or null when unavailable
 */
fun selectTextColors(
    supportsDarkText: Boolean?,
    reportedColors: List<Int> = emptyList(),
    palette: PaletteTones? = null,
): TextColors {
  if (supportsDarkText == null) {
    return TextColors(NeutralTones.light, useDarkBars = false)
  }
  val tones = palette ?: NeutralTones
  // Hintless wallpapers (mid-luminance, gradients) get whichever tone survives their worst-case
  // contrast across every reported colour — no fixed lightness gate, since any threshold rides a
  // boundary on some wallpaper (e.g. gradients that straddle the dark/light tone crossover).
  //
  // Reported colors can be unfaithful to the rendered frame (e.g. Doodle reports its theme palette
  // without area weighting), so a single outlier swatch can veto the primary. When the minimax
  // winner conflicts with the primary-only verdict, a self-contradictory report (luminance spread
  // beyond REPORT_SPREAD_MAX) defers to the primary — the color Android documents as dominant —
  // while a coherent report keeps the minimax winner (design.md D2 revision 4).
  val darkText =
      when {
        supportsDarkText -> true
        reportedColors.isEmpty() -> false
        else -> {
          val minimaxDark = darkToneContrastsAtLeastAsWell(reportedColors, tones)
          val primaryDark = darkToneContrastsAtLeastAsWell(listOf(reportedColors.first()), tones)
          when {
            minimaxDark == primaryDark -> minimaxDark
            luminanceSpread(reportedColors) > REPORT_SPREAD_MAX -> primaryDark
            else -> minimaxDark
          }
        }
      }
  return if (darkText) {
    TextColors(tones.dark, useDarkBars = true)
  } else {
    TextColors(tones.light, useDarkBars = false)
  }
}
