package io.github.naumanbutt2002.offlineassistant.ui.settings

import java.util.Locale

/** Short labels for the settings screen, derived from file names and llama.cpp's model description. */
internal object ModelLabels {

    private const val QUANT = "I?Q\\d+(?:_[A-Z0-9]+)*|BF16|F16|F32"

    /** A quantisation tag between separators: "gemma-3-1b-it-Q4_K_M.gguf" contains "Q4_K_M". */
    private val FILE_QUANT = Regex("(?<![A-Za-z0-9])($QUANT)(?![A-Za-z0-9])", RegexOption.IGNORE_CASE)

    /** llama.cpp file type names: "Q4_K - Medium", "Q8_0", "IQ4_NL - 4.5 bpw". */
    private val DESCRIPTION_QUANT =
        Regex("(?<![A-Za-z0-9])($QUANT)(?:\\s+-\\s+(Small|Medium|Large))?(?![A-Za-z0-9])", RegexOption.IGNORE_CASE)

    /**
     * The quantisation, e.g. "Q4_K_M", from the file name, or else from the model description
     * ("gemma3 1B Q4_K - Medium" gives "Q4_K_M"). Null if neither names one.
     */
    fun quantization(fileName: String, description: String? = null): String? {
        val base = fileName.removeSuffix(".gguf").removeSuffix(".GGUF")
        FILE_QUANT.findAll(base).lastOrNull()?.let { return it.groupValues[1].uppercase(Locale.ROOT) }
        val match = description?.let { DESCRIPTION_QUANT.findAll(it).lastOrNull() } ?: return null
        val type = match.groupValues[1].uppercase(Locale.ROOT)
        val size = match.groupValues[2]
        return if (size.isEmpty()) type else "${type}_${size.first().uppercaseChar()}"
    }

    /** Context sizes in tokens as people read them: 2048 is "2K", 1536 stays "1536". */
    fun contextLabel(tokens: Int): String =
        if (tokens >= 1024 && tokens % 1024 == 0) "${tokens / 1024}K" else tokens.toString()

    /** Joins the parts of a details line with the app's " · " separator, skipping blanks. */
    fun joinParts(vararg parts: String?): String = parts.filterNot { it.isNullOrBlank() }.joinToString(" · ")
}
