package dev.arya.investmenttracker.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {
    val Dashboard: ImageVector by lazy {
        icon("Dashboard") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                moveTo(3f, 13f); horizontalLineTo(11f); verticalLineTo(3f); horizontalLineTo(3f); close()
                moveTo(3f, 21f); horizontalLineTo(11f); verticalLineTo(15f); horizontalLineTo(3f); close()
                moveTo(13f, 21f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(13f); close()
                moveTo(13f, 3f); verticalLineTo(9f); horizontalLineTo(21f); verticalLineTo(3f); close()
            }
        }
    }

    val Assets: ImageVector by lazy {
        icon("Assets") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
                moveTo(16f, 7f); verticalLineTo(5f); curveTo(16f, 3.9f, 15.1f, 3f, 14f, 3f)
                horizontalLineTo(10f); curveTo(8.9f, 3f, 8f, 3.9f, 8f, 5f); verticalLineTo(7f)
                moveTo(16f, 13f); horizontalLineTo(18f)
            }
        }
    }

    val Reports: ImageVector by lazy {
        icon("Reports") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f); horizontalLineTo(20f)
                moveTo(6f, 16f); verticalLineTo(11f)
                moveTo(10f, 16f); verticalLineTo(7f)
                moveTo(14f, 16f); verticalLineTo(10f)
                moveTo(18f, 16f); verticalLineTo(5f)
            }
        }
    }

    val Add: ImageVector by lazy {
        icon("Add") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        icon("TrendingUp") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 17f); lineTo(9f, 11f); lineTo(13f, 15f); lineTo(21f, 7f)
                moveTo(15f, 7f); horizontalLineTo(21f); verticalLineTo(13f)
            }
        }
    }

    val TrendingDown: ImageVector by lazy {
        icon("TrendingDown") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f); lineTo(9f, 13f); lineTo(13f, 9f); lineTo(21f, 17f)
                moveTo(15f, 17f); horizontalLineTo(21f); verticalLineTo(11f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f); horizontalLineTo(5f)
                moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val ShieldLock: ImageVector by lazy {
        icon("ShieldLock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); lineTo(19f, 6f); verticalLineTo(11f)
                curveTo(19f, 15.8f, 16f, 19.6f, 12f, 21f)
                curveTo(8f, 19.6f, 5f, 15.8f, 5f, 11f); verticalLineTo(6f); close()
                moveTo(12f, 10f); verticalLineTo(14f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(16f, 3f); verticalLineTo(7f)
                moveTo(8f, 3f); verticalLineTo(7f)
                moveTo(4f, 10f); horizontalLineTo(20f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f); horizontalLineTo(8f); lineTo(19f, 9f); lineTo(15f, 5f); lineTo(4f, 16f); close()
            }
        }
    }

    val Delete: ImageVector by lazy {
        icon("Delete") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f); horizontalLineTo(20f)
                moveTo(9f, 7f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(7f)
                moveTo(6f, 7f); verticalLineTo(20f); horizontalLineTo(18f); verticalLineTo(7f)
            }
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 5f); lineTo(9f, 11f)
                moveTo(9f, 13f); lineTo(15f, 19f)
                moveTo(17f, 4f); curveTo(18.1f, 4f, 19f, 4.9f, 19f, 6f)
                curveTo(19f, 7.1f, 18.1f, 8f, 17f, 8f)
                curveTo(15.9f, 8f, 15f, 7.1f, 15f, 6f)
                curveTo(15f, 4.9f, 15.9f, 4f, 17f, 4f)
            }
        }
    }

    private inline fun icon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()
}
