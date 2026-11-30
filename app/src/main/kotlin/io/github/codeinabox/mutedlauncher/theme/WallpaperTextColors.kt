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

/**
 * True when the dark tone's contrast against the primary color is at least the light tone's (ties
 * resolve to dark text, per the wallpaper-text-polarity spec).
 */
private fun darkToneContrastsAtLeastAsWell(primaryColor: Int, tones: PaletteTones): Boolean =
    contrastRatio(relativeLuminance(primaryColor), relativeLuminance(tones.dark)) >=
        contrastRatio(relativeLuminance(primaryColor), relativeLuminance(tones.light))

/**
 * @param supportsDarkText the wallpaper's dark-text hint, or null when the system reports no
 *   wallpaper colours
 * @param primaryColor the wallpaper's primary colour as ARGB, or null when the system reports no
 *   wallpaper colours or provides no primary colour
 * @param palette accent tones from the system palette, or null when unavailable
 */
fun selectTextColors(
    supportsDarkText: Boolean?,
    primaryColor: Int? = null,
    palette: PaletteTones? = null,
): TextColors {
  if (supportsDarkText == null) {
    return TextColors(NeutralTones.light, useDarkBars = false)
  }
  val tones = palette ?: NeutralTones
  // Hintless wallpapers (mid-luminance, gradients) get whichever tone contrasts more against the
  // reported primary colour — no fixed lightness gate, since any threshold rides a boundary on
  // some wallpaper (e.g. the gray gradient whose primary measures ~0.53 luminance).
  val darkText =
      supportsDarkText ||
          (primaryColor != null && darkToneContrastsAtLeastAsWell(primaryColor, tones))
  return if (darkText) {
    TextColors(tones.dark, useDarkBars = true)
  } else {
    TextColors(tones.light, useDarkBars = false)
  }
}
