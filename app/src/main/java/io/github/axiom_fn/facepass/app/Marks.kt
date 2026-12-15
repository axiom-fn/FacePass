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

    /** A padlock, shut: the choice of apps is kept from change. */
    val Locked: ImageVector by lazy { padlock("Locked", open = false) }

    /** A padlock, open: apps may be chosen and left. */
    val Unlocked: ImageVector by lazy { padlock("Unlocked", open = true) }

    /**
     * The body, its keyhole and the shackle, spanning the height the globe's ring spans so that the two stand
     * level. An open padlock keeps the shackle where it is and lets its right side out of the body.
     */
    private fun padlock(name: String, open: Boolean): ImageVector =
        ImageVector.Builder(name, 20.dp, 20.dp, 20f, 20f).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f) {
                moveTo(6.25f, 8.75f)
                lineTo(13.75f, 8.75f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.75f, 10.75f)
                lineTo(15.75f, 15.75f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.75f, 17.75f)
                lineTo(6.25f, 17.75f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.25f, 15.75f)
                lineTo(4.25f, 10.75f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.25f, 8.75f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(7f, 8.75f)
                lineTo(7f, 5.25f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13f, 5.25f)
                lineTo(13f, if (open) 6.25f else 8.75f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(10f, 12.15f)
                arcTo(1.1f, 1.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 14.35f)
                arcTo(1.1f, 1.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 12.15f)
                close()
            }
        }.build()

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
