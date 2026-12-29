package app.fmx.ui.settings

import android.content.Context

/** The person's choices, in one small saved file. No database for three rows. */
object SettingsStore {
    private const val FILE = "settings"
    const val APPEARANCE = "appearance"
    const val LANGUAGE = "language"
    const val OUTPUT = "output"

    fun appearance(context: Context): String = read(context, APPEARANCE, "system")

    fun language(context: Context): String = read(context, LANGUAGE, "system")

    fun output(context: Context): String = read(context, OUTPUT, "media")

    fun write(
        context: Context,
        key: String,
        value: String,
    ) {
        context
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(key, value)
            .apply()
    }

    private fun read(
        context: Context,
        key: String,
        fallback: String,
    ): String = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(key, fallback) ?: fallback
}
