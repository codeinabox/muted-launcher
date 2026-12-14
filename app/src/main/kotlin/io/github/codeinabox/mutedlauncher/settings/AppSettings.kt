package io.github.codeinabox.mutedlauncher.settings

/** Horizontal text alignment of app-list entries. */
enum class ListAlignment {
  Left,
  Center,
  Right,
}

/** Font size of app-list entry text. */
enum class ListFontSize {
  Small,
  Medium,
  Large,
}

/** Strength of the scrim drawn over the app-list screen; Off draws no scrim. */
enum class ListScrim {
  Off,
  Subtle,
  Medium,
}

/** All persisted launcher settings, with defaults matching the unset state. */
data class AppSettings(
    val alignment: ListAlignment = ListAlignment.Left,
    val outlineEnabled: Boolean = true,
    val fontSize: ListFontSize = ListFontSize.Medium,
    val scrim: ListScrim = ListScrim.Off,
)
