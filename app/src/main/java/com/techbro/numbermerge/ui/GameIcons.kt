package com.techbro.numbermerge.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Asset-free icon set. Every glyph is drawn with vector paths so the app needs no PNGs,
 * icon fonts or external icon dependencies.
 */
object GameIcons {

    /** A faceted diamond, used for the gem counter. */
    val Diamond: ImageVector by lazy {
        ImageVector.Builder(
            name = "Diamond",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 3f)
                lineTo(18f, 3f)
                lineTo(22f, 9f)
                lineTo(12f, 21f)
                lineTo(2f, 9f)
                close()
            }
        }.build()
    }

    /** A three-point crown, used for the level counter. */
    val Crown: ImageVector by lazy {
        ImageVector.Builder(
            name = "Crown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 18f)
                lineTo(2f, 6f)
                lineTo(7f, 11f)
                lineTo(12f, 3f)
                lineTo(17f, 11f)
                lineTo(22f, 6f)
                lineTo(21f, 18f)
                close()
            }
        }.build()
    }

    /** A megaphone, used for the hint / boost button. */
    val Megaphone: ImageVector by lazy {
        ImageVector.Builder(
            name = "Megaphone",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 10f)
                lineTo(14f, 5f)
                lineTo(14f, 19f)
                lineTo(4f, 14f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(16f, 8f)
                lineTo(20f, 8f)
                lineTo(20f, 16f)
                lineTo(16f, 16f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 15f)
                lineTo(9f, 15f)
                lineTo(8f, 21f)
                lineTo(5f, 21f)
                close()
            }
        }.build()
    }

    /** A curved arrow, used for undo. */
    val Undo: ImageVector by lazy {
        ImageVector.Builder(
            name = "Undo",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 5f)
                lineTo(4f, 9.5f)
                lineTo(9f, 14f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 9.5f)
                lineTo(14f, 9.5f)
                curveTo(18.5f, 9.5f, 20f, 12f, 20f, 15f)
                curveTo(20f, 18f, 18f, 20f, 14.5f, 20f)
            }
        }.build()
    }

    /** A gift box with a ribbon, used for the daily reward button. */
    val Gift: ImageVector by lazy {
        ImageVector.Builder(
            name = "Gift",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 10f)
                lineTo(21f, 10f)
                lineTo(20f, 21f)
                lineTo(4f, 21f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(2.5f, 6.5f)
                lineTo(21.5f, 6.5f)
                lineTo(21.5f, 10f)
                lineTo(2.5f, 10f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(10.2f, 6.5f)
                lineTo(13.8f, 6.5f)
                lineTo(13.8f, 21f)
                lineTo(10.2f, 21f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 6.5f)
                curveTo(12f, 3.2f, 9.4f, 2.2f, 8.2f, 3.6f)
                curveTo(7.4f, 4.5f, 8.2f, 6.5f, 12f, 6.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 6.5f)
                curveTo(12f, 3.2f, 14.6f, 2.2f, 15.8f, 3.6f)
                curveTo(16.6f, 4.5f, 15.8f, 6.5f, 12f, 6.5f)
                close()
            }
        }.build()
    }

    /** Two vertical bars, used for pause. */
    val Pause: ImageVector by lazy {
        ImageVector.Builder(
            name = "Pause",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(7f, 5f)
                lineTo(10.5f, 5f)
                lineTo(10.5f, 19f)
                lineTo(7f, 19f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(13.5f, 5f)
                lineTo(17f, 5f)
                lineTo(17f, 19f)
                lineTo(13.5f, 19f)
                close()
            }
        }.build()
    }

    /** A bomb, used for the power tile in the bottom-left corner. */
    val Bomb: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bomb",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(10.6f, 8.4f)
                curveTo(7.6f, 8.4f, 5.2f, 10.8f, 5.2f, 13.8f)
                curveTo(5.2f, 16.8f, 7.6f, 19.2f, 10.6f, 19.2f)
                curveTo(13.6f, 19.2f, 16f, 16.8f, 16f, 13.8f)
                curveTo(16f, 10.8f, 13.6f, 8.4f, 10.6f, 8.4f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(14.4f, 7.6f)
                lineTo(16.4f, 5.6f)
                lineTo(17.6f, 6.8f)
                lineTo(15.6f, 8.8f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(17.4f, 4.6f)
                lineTo(19.4f, 2.8f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(18.6f, 1.2f)
                curveTo(19.4f, 2.6f, 20.6f, 3.2f, 21.4f, 3.4f)
                curveTo(20.4f, 4.4f, 19f, 4.4f, 18.2f, 3.6f)
                curveTo(17.6f, 3f, 17.8f, 2f, 18.6f, 1.2f)
                close()
            }
        }.build()
    }

    /** A close cross, used in dialogs. */
    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "Close",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    /** A left-pointing chevron, used for back buttons. */
    val ChevronLeft: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronLeft",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 5f)
                lineTo(8f, 12f)
                lineTo(15f, 19f)
            }
        }.build()
    }

    /** A music note, used for the background music toggle. */
    val MusicNote: ImageVector by lazy {
        ImageVector.Builder(
            name = "MusicNote",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 3f)
                lineTo(19f, 14.2f)
                curveTo(18.2f, 13.4f, 17f, 13f, 15.8f, 13f)
                curveTo(14.3f, 13f, 13f, 13.6f, 12f, 14.6f)
                lineTo(12f, 18.4f)
                curveTo(12.8f, 17.6f, 14f, 17f, 15.2f, 17f)
                curveTo(16.7f, 17f, 17.9f, 17.7f, 18.9f, 18.8f)
                lineTo(18.9f, 3f)
                close()
            }
        }.build()
    }

    /** A speaker, used for the sound effects toggle. */
    val Speaker: ImageVector by lazy {
        ImageVector.Builder(
            name = "Speaker",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 9f)
                lineTo(7f, 9f)
                lineTo(12f, 4f)
                lineTo(12f, 20f)
                lineTo(7f, 15f)
                lineTo(3f, 15f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(15.5f, 9f)
                curveTo(17f, 10.5f, 17.8f, 12.4f, 17.8f, 14.6f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(15.5f, 6.2f)
                curveTo(18.4f, 8.7f, 20f, 12f, 20f, 15.4f)
            }
        }.build()
    }

    /** A phone with vibration waves, used for the haptics toggle. */
    val Vibration: ImageVector by lazy {
        ImageVector.Builder(
            name = "Vibration",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // The phone body.
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 3.5f)
                lineTo(15f, 3.5f)
                curveTo(16.1f, 3.5f, 17f, 4.4f, 17f, 5.5f)
                lineTo(17f, 18.5f)
                curveTo(17f, 19.6f, 16.1f, 20.5f, 15f, 20.5f)
                lineTo(9f, 20.5f)
                curveTo(7.9f, 20.5f, 7f, 19.6f, 7f, 18.5f)
                lineTo(7f, 5.5f)
                curveTo(7f, 4.4f, 7.9f, 3.5f, 9f, 3.5f)
                close()
            }
            // Vibration waves on the right.
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(19.8f, 9f)
                lineTo(21.4f, 9f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(19.8f, 12f)
                lineTo(21.4f, 12f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(19.8f, 15f)
                lineTo(21.4f, 15f)
            }
            // Vibration waves on the left.
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.2f, 9f)
                lineTo(2.6f, 9f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.2f, 12f)
                lineTo(2.6f, 12f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.2f, 15f)
                lineTo(2.6f, 15f)
            }
        }.build()
    }
}
