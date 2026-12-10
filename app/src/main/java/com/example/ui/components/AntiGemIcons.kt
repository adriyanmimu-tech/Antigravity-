package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AntiGemIcons {

    val Folder: ImageVector by lazy {
        icon("Folder") {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 6f)
                curveTo(3f, 4.9f, 3.9f, 4f, 5f, 4f)
                horizontalLineTo(10f)
                lineTo(12f, 6f)
                horizontalLineTo(19f)
                curveTo(20.1f, 6f, 21f, 6.9f, 21f, 8f)
                verticalLineTo(18f)
                curveTo(21f, 19.1f, 20.1f, 20f, 19f, 20f)
                horizontalLineTo(5f)
                curveTo(3.9f, 20f, 3f, 19.1f, 3f, 18f)
                close()
            }
        }
    }

    val CodeFile: ImageVector by lazy {
        icon("CodeFile") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(8f)
                close()
                moveTo(14f, 2f)
                verticalLineTo(8f)
                horizontalLineTo(20f)
                moveTo(10f, 13f)
                lineTo(8f, 15f)
                lineTo(10f, 17f)
                moveTo(14f, 13f)
                lineTo(16f, 15f)
                lineTo(14f, 17f)
            }
        }
    }

    val CodeBrackets: ImageVector by lazy {
        icon("CodeBrackets") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 6f)
                lineTo(2f, 12f)
                lineTo(8f, 18f)
                moveTo(16f, 6f)
                lineTo(22f, 12f)
                lineTo(16f, 18f)
                moveTo(14f, 4f)
                lineTo(10f, 20f)
            }
        }
    }

    val SparkleAgent: ImageVector by lazy {
        icon("SparkleAgent") {
            path(fill = SolidColor(Color.White), pathFillType = PathFillType.NonZero) {
                moveTo(12f, 2f)
                lineTo(14.5f, 9.5f)
                lineTo(22f, 12f)
                lineTo(14.5f, 14.5f)
                lineTo(12f, 22f)
                lineTo(9.5f, 14.5f)
                lineTo(2f, 12f)
                lineTo(9.5f, 9.5f)
                close()
            }
        }
    }

    val Terminal: ImageVector by lazy {
        icon("Terminal") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 17f)
                lineTo(10f, 11f)
                lineTo(4f, 5f)
                moveTo(12f, 19f)
                horizontalLineTo(20f)
            }
        }
    }

    val HubLayers: ImageVector by lazy {
        icon("HubLayers") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(2f, 7f)
                lineTo(12f, 12f)
                lineTo(22f, 7f)
                close()
                moveTo(2f, 12f)
                lineTo(12f, 17f)
                lineTo(22f, 12f)
                moveTo(2f, 17f)
                lineTo(12f, 22f)
                lineTo(22f, 17f)
            }
        }
    }

    val Save: ImageVector by lazy {
        icon("Save") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                horizontalLineTo(16f)
                lineTo(21f, 8f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                close()
                moveTo(17f, 21f)
                verticalLineTo(13f)
                horizontalLineTo(7f)
                verticalLineTo(21f)
                moveTo(7f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(15f)
            }
        }
    }

    val GitBranch: ImageVector by lazy {
        icon("GitBranch") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3f)
                verticalLineTo(15f)
                moveTo(18f, 9f)
                curveTo(18f, 12.3f, 15.3f, 15f, 12f, 15f)
                horizontalLineTo(6f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 18f)
                arcTo(2.5f, 2.5f, 0f, true, true, 6.01f, 18f)
                moveTo(6f, 6f)
                arcTo(2.5f, 2.5f, 0f, true, true, 6.01f, 6f)
                moveTo(18f, 6f)
                arcTo(2.5f, 2.5f, 0f, true, true, 18.01f, 6f)
            }
        }
    }

    val Undo: ImageVector by lazy {
        icon("Undo") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 14f)
                lineTo(4f, 9f)
                lineTo(9f, 4f)
                moveTo(20f, 20f)
                verticalLineTo(13f)
                curveTo(20f, 10.8f, 18.2f, 9f, 16f, 9f)
                horizontalLineTo(4f)
            }
        }
    }

    val Redo: ImageVector by lazy {
        icon("Redo") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 14f)
                lineTo(20f, 9f)
                lineTo(15f, 4f)
                moveTo(4f, 20f)
                verticalLineTo(13f)
                curveTo(4f, 10.8f, 5.8f, 9f, 8f, 9f)
                horizontalLineTo(20f)
            }
        }
    }

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
