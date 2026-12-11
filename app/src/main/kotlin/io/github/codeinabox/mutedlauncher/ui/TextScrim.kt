package io.github.codeinabox.mutedlauncher.ui

import androidx.compose.ui.graphics.Color
import io.github.codeinabox.mutedlauncher.settings.ListScrim
import io.github.codeinabox.mutedlauncher.theme.TextColors

/**
 * Scrim opacity per [ListScrim] strength; Off maps to no scrim and is not listed. Subtle matches
 * the AOSP SystemUI lock screen scrim (KEYGUARD_SCRIM_ALPHA = 0.2f); Medium is double that.
 */
private val SCRIM_ALPHA =
    mapOf(
        ListScrim.Subtle to 0.2f,
        ListScrim.Medium to 0.4f,
    )

/**
 * Inverse of the selected text tone: dark text pairs with light, light text with dark. Shared by
 * the outline and the scrim so both treatments invert the text tone the same way. Exposed for
 * testing.
 */
internal fun inverseToneColorFor(textColors: TextColors): Color =
    if (textColors.useDarkBars) Color.White else Color.Black

/**
 * Scrim color for entry text: the inverse text tone at the strength's opacity, or null for
 * [ListScrim.Off] which draws no scrim at all. Exposed for testing.
 */
internal fun scrimColorFor(textColors: TextColors, scrim: ListScrim): Color? {
  val alpha = SCRIM_ALPHA[scrim] ?: return null
  return inverseToneColorFor(textColors).copy(alpha = alpha)
}
