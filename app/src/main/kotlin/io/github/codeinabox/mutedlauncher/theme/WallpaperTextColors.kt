package io.github.codeinabox.mutedlauncher.theme

import kotlin.math.abs
import kotlin.math.pow

data class PaletteTones(val light: Int, val dark: Int)

data class TextColors(val textColor: Int, val useDarkBars: Boolean)

val NeutralTones = PaletteTones(light = 0xFFF2F2F2.toInt(), dark = 0xFF1A1A1A.toInt())

/**
 * Gate for treating a wallpaper primary color as light enough for dark text (spec:
 * wallpaper-text-polarity).
 */
internal const val LIGHT_PRIMARY_LUMINANCE = 0.55

/**
 * Saturation cap on the light-primary override, so near-neutral surfaces qualify but bright accents
 * do not.
 */
internal const val LIGHT_PRIMARY_MAX_SATURATION = 0.25

/** sRGB linearization and luminance weights per the WCAG 2.x relative-luminance formula. */
private const val SRGB_LINEARIZATION_THRESHOLD = 0.03928
private const val SRGB_LINEARIZATION_DIVISOR = 12.92
private const val SRGB_LINEARIZATION_OFFSET = 0.055
private const val SRGB_LINEARIZATION_SCALE = 1.055
private const val SRGB_LINEARIZATION_GAMMA = 2.4
private const val LUMINANCE_RED_WEIGHT = 0.2126
private const val LUMINANCE_GREEN_WEIGHT = 0.7152
private const val LUMINANCE_BLUE_WEIGHT = 0.0722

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

/** HSL saturation of an ARGB color, matching ColorUtils.colorToHSL. */
fun saturation(argb: Int): Double {
  val r = (argb shr 16 and 0xFF) / 255.0
  val g = (argb shr 8 and 0xFF) / 255.0
  val b = (argb and 0xFF) / 255.0
  val delta = maxOf(r, g, b) - minOf(r, g, b)
  if (delta == 0.0) return 0.0
  val lightness = (maxOf(r, g, b) + minOf(r, g, b)) / 2
  return delta / (1 - abs(2 * lightness - 1))
}

/** True when a primary color is clearly light: bright enough for dark text and near-neutral. */
private fun isClearlyLight(argb: Int): Boolean =
    relativeLuminance(argb) >= LIGHT_PRIMARY_LUMINANCE &&
        saturation(argb) <= LIGHT_PRIMARY_MAX_SATURATION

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
  // Mid-luminance wallpapers get no hint even when they are clearly light (e.g. RGB 204,211,219
  // measures ~0.65 against the system's 0.70 hint threshold); the primary colour recovers those.
  val darkText = supportsDarkText || (primaryColor != null && isClearlyLight(primaryColor))
  return if (darkText) {
    TextColors(tones.dark, useDarkBars = true)
  } else {
    TextColors(tones.light, useDarkBars = false)
  }
}
