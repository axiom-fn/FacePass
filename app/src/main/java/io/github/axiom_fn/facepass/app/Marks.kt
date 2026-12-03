package io.github.axiom_fn.facepass.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The marks: the title bar's icons, drawn as Miuix draws its own, white on a 20-unit square and tinted where used. */
object Marks {

    /** A ringed "i", for what FacePass is. */
    val Info: ImageVector by lazy {
        ImageVector.Builder("Info", 20.dp, 20.dp, 20f, 20f).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f) {
                moveTo(10f, 2.25f)
                arcTo(7.75f, 7.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 17.75f)
                arcTo(7.75f, 7.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 2.25f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
                moveTo(10f, 9f)
                lineTo(10f, 13.9f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(10f, 5.6f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 7.6f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 5.6f)
                close()
            }
        }.build()
    }

    /** A globe, its ring, one meridian and the equator, for the language. */
    val Globe: ImageVector by lazy {
        ImageVector.Builder("Globe", 20.dp, 20.dp, 20f, 20f).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f) {
                moveTo(10f, 2.25f)
                arcTo(7.75f, 7.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 17.75f)
                arcTo(7.75f, 7.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 2.25f)
                close()
                moveTo(10f, 2.25f)
                arcTo(3.4f, 7.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 17.75f)
                arcTo(3.4f, 7.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 2.25f)
                close()
                moveTo(2.25f, 10f)
                lineTo(17.75f, 10f)
            }
        }.build()
    }
}
