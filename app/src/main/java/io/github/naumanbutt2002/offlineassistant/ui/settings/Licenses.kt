package io.github.naumanbutt2002.offlineassistant.ui.settings

import androidx.annotation.StringRes
import io.github.naumanbutt2002.offlineassistant.R

/** An open-source project bundled in the APK, with its licence text in `assets/licenses/`. */
internal data class LicenseEntry(
    val name: String,
    val licence: String,
    @param:StringRes val purpose: Int,
    val assetPath: String,
)

internal object OpenSourceLicenses {
    private const val MIT = "MIT License"
    private const val OFL = "SIL Open Font License 1.1"
    private const val APACHE = "Apache License 2.0"

    const val GEMMA_TERMS_URL = "https://ai.google.dev/gemma/terms"

    val entries: List<LicenseEntry> = listOf(
        LicenseEntry("llama.cpp", MIT, R.string.prefs_licence_purpose_llama, "licenses/llama.cpp-MIT.txt"),
        LicenseEntry("Inter", OFL, R.string.prefs_licence_purpose_inter, "licenses/font-inter-OFL.txt"),
        LicenseEntry("Space Grotesk", OFL, R.string.prefs_licence_purpose_grotesk, "licenses/font-spacegrotesk-OFL.txt"),
        LicenseEntry("JetBrains Mono", OFL, R.string.prefs_licence_purpose_mono, "licenses/font-jetbrainsmono-OFL.txt"),
        LicenseEntry(
            "AndroidX, Jetpack Compose, Kotlin",
            APACHE,
            R.string.prefs_licence_purpose_androidx,
            "licenses/androidx-kotlin-Apache-2.0.txt",
        ),
    )
}

/**
 * Licence files are hard-wrapped at about 75 columns, which turns ragged on a 360 dp phone. This
 * rejoins the lines of each paragraph so the text wraps to the screen. The words are unchanged:
 * paragraphs stay apart, short upper-case headings ("PREAMBLE") keep their own line, and rules made
 * of dashes become paragraph breaks.
 */
internal object LicenseText {

    private val RULE = Regex("^[-=_*]{3,}$")

    fun reflow(text: String): String {
        val paragraphs = mutableListOf<MutableList<String>>()
        var current = mutableListOf<String>()
        fun endParagraph() {
            if (current.isNotEmpty()) paragraphs += current
            current = mutableListOf()
        }
        text.lineSequence().map { it.trim() }.forEach { line ->
            if (line.isEmpty() || RULE.matches(line)) endParagraph() else current += line
        }
        endParagraph()
        return paragraphs.joinToString("\n\n") { lines ->
            val first = lines.first()
            if (lines.size > 1 && isHeading(first)) first + "\n" + lines.drop(1).joinToString(" ")
            else lines.joinToString(" ")
        }
    }

    /** "PERMISSION & CONDITIONS" but not "THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY…". */
    private fun isHeading(line: String): Boolean =
        line.length <= 40 &&
            line.any { it.isLetter() } &&
            line.none { it.isLowerCase() } &&
            line.last() !in ".,;:"
}
