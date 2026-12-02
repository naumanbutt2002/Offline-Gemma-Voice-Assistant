package io.github.naumanbutt2002.offlineassistant.chat

import java.util.Locale

object ModelNames {
    private val QUANT_OR_FORMAT = Regex("^(q\\d.*|iq\\d.*|f16|f32|bf16|gguf|it|instruct|chat|qat)$", RegexOption.IGNORE_CASE)
    private val SIZE = Regex("^\\d+(\\.\\d+)?[bm]$", RegexOption.IGNORE_CASE)

    /**
     * A short, readable model name from a GGUF file name: drops the extension, quantisation and
     * "it"/"instruct" tags, capitalises words and upper-cases sizes. Falls back to the file name.
     */
    fun displayName(fileName: String): String {
        val words = fileName.removeSuffix(".gguf").removeSuffix(".GGUF")
            .split('-', '_', ' ')
            .filter { it.isNotBlank() }
        val kept = words.takeWhile { !QUANT_OR_FORMAT.matches(it) }.ifEmpty { return fileName }
        return kept.joinToString(" ") { word ->
            when {
                SIZE.matches(word) -> word.uppercase(Locale.ROOT)
                else -> word.replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
        }
    }
}
