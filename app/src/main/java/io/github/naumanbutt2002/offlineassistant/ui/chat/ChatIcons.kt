package io.github.naumanbutt2002.offlineassistant.ui.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The line icons from the approved mockups (24-unit grid, round 1.8 strokes). Material's closest
 * equivalents differ visibly at this size (EditNote is a list, Tune has three sliders), so the
 * mockups' paths are used as they are. Colour comes from the `Icon` tint.
 */
internal object ChatIcons {

    /** Square with a pencil: New chat. */
    val NewChat: ImageVector by lazy {
        lineIcon(
            "NewChat",
            "M12 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-6",
            "M17.5 3.5a2.1 2.1 0 0 1 3 3L13 14l-4 1 1-4z",
        )
    }

    /** Two sliders: Settings. */
    val Settings: ImageVector by lazy {
        lineIcon(
            "Settings",
            "M4 7h10M18 7h2M4 17h4M12 17h8",
            "M18 7a2 2 0 1 1-4 0a2 2 0 1 1 4 0z",
            "M12 17a2 2 0 1 1-4 0a2 2 0 1 1 4 0z",
        )
    }

    /** Two overlapping rounded squares: Copy. */
    val Copy: ImageVector by lazy {
        lineIcon(
            "Copy",
            "M11 9h7a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z",
            "M5 15V6a2 2 0 0 1 2-2h9",
        )
    }

    /** Circular arrow: Try again. */
    val Retry: ImageVector by lazy { lineIcon("Retry", "M20 12a8 8 0 1 1-2.3-5.6M20 4v5h-5") }

    /** Circled "i": Reply details. */
    val Info: ImageVector by lazy {
        lineIcon("Info", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0z", "M12 11v5M12 8h.01")
    }

    private fun lineIcon(name: String, vararg paths: String, strokeWidth: Float = 1.8f): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = false).apply {
            paths.forEach { data ->
                addPath(
                    pathData = addPathNodes(data),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
