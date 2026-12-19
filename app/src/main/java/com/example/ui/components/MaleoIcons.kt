package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Kumpulan 25 ikon vektor ringan khusus Maleo Scan agar tidak perlu membundel
 * material-icons-extended (~7.000 ikon / ~22 MB DEX yang membesar >150 MB saat diinstal).
 */
object MaleoIcons {

    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black), pathBuilder = block)
        }.build()

    val Dashboard: ImageVector by lazy {
        icon("Dashboard") {
            moveTo(3f, 13f); horizontalLineTo(11f); verticalLineTo(3f); horizontalLineTo(3f); close()
            moveTo(3f, 21f); horizontalLineTo(11f); verticalLineTo(15f); horizontalLineTo(3f); close()
            moveTo(13f, 21f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(13f); close()
            moveTo(13f, 3f); verticalLineTo(9f); horizontalLineTo(21f); verticalLineTo(3f); close()
        }
    }

    val Assignment: ImageVector by lazy {
        icon("Assignment") {
            moveTo(19f, 3f); horizontalLineTo(14.82f)
            curveTo(14.4f, 1.84f, 13.3f, 1f, 12f, 1f)
            curveTo(10.7f, 1f, 9.6f, 1.84f, 9.18f, 3f)
            horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(12f, 3f); curveTo(12.55f, 3f, 13f, 3.45f, 13f, 4f)
            curveTo(13f, 4.55f, 12.55f, 5f, 12f, 5f)
            curveTo(11.45f, 5f, 11f, 4.55f, 11f, 4f)
            curveTo(11f, 3.45f, 11.45f, 3f, 12f, 3f); close()
            moveTo(14f, 17f); horizontalLineTo(7f); verticalLineTo(15f); horizontalLineTo(14f); close()
            moveTo(17f, 13f); horizontalLineTo(7f); verticalLineTo(11f); horizontalLineTo(17f); close()
            moveTo(17f, 9f); horizontalLineTo(7f); verticalLineTo(7f); horizontalLineTo(17f); close()
        }
    }

    val DocumentScanner: ImageVector by lazy {
        icon("DocumentScanner") {
            moveTo(7f, 3f); horizontalLineTo(4f); verticalLineTo(6f); horizontalLineTo(2f); verticalLineTo(1f); horizontalLineTo(7f); close()
            moveTo(22f, 6f); verticalLineTo(1f); horizontalLineTo(17f); verticalLineTo(3f); horizontalLineTo(20f); verticalLineTo(6f); close()
            moveTo(7f, 21f); horizontalLineTo(4f); verticalLineTo(18f); horizontalLineTo(2f); verticalLineTo(23f); horizontalLineTo(7f); close()
            moveTo(20f, 18f); verticalLineTo(21f); horizontalLineTo(17f); verticalLineTo(23f); horizontalLineTo(22f); verticalLineTo(18f); close()
            moveTo(19f, 18f); curveTo(19f, 19.1f, 18.1f, 20f, 17f, 20f)
            horizontalLineTo(7f); curveTo(5.9f, 20f, 5f, 19.1f, 5f, 18f)
            verticalLineTo(6f); curveTo(5f, 4.9f, 5.9f, 4f, 7f, 4f)
            horizontalLineTo(17f); curveTo(18.1f, 4f, 19f, 4.9f, 19f, 6f); close()
            moveTo(15f, 8f); horizontalLineTo(9f); verticalLineTo(10f); horizontalLineTo(15f); close()
            moveTo(15f, 11f); horizontalLineTo(9f); verticalLineTo(13f); horizontalLineTo(15f); close()
            moveTo(15f, 14f); horizontalLineTo(9f); verticalLineTo(16f); horizontalLineTo(15f); close()
        }
    }

    val Assessment: ImageVector by lazy {
        icon("Assessment") {
            moveTo(19f, 3f); horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(9f, 17f); horizontalLineTo(7f); verticalLineTo(10f); horizontalLineTo(9f); close()
            moveTo(13f, 17f); horizontalLineTo(11f); verticalLineTo(7f); horizontalLineTo(13f); close()
            moveTo(17f, 17f); horizontalLineTo(15f); verticalLineTo(13f); horizontalLineTo(17f); close()
        }
    }

    val Analytics: ImageVector by lazy {
        icon("Analytics") {
            moveTo(19f, 3f); horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(9f, 17f); horizontalLineTo(7f); verticalLineTo(12f); horizontalLineTo(9f); close()
            moveTo(13f, 17f); horizontalLineTo(11f); verticalLineTo(14f); horizontalLineTo(13f); close()
            moveTo(13f, 12f); horizontalLineTo(11f); verticalLineTo(10f); horizontalLineTo(13f); close()
            moveTo(17f, 17f); horizontalLineTo(15f); verticalLineTo(7f); horizontalLineTo(17f); close()
        }
    }

    val Description: ImageVector by lazy {
        icon("Description") {
            moveTo(14f, 2f); horizontalLineTo(6f)
            curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f); verticalLineTo(20f)
            curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f); horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(8f); close()
            moveTo(16f, 18f); horizontalLineTo(8f); verticalLineTo(16f); horizontalLineTo(16f); close()
            moveTo(16f, 14f); horizontalLineTo(8f); verticalLineTo(12f); horizontalLineTo(16f); close()
            moveTo(13f, 9f); verticalLineTo(3.5f); lineTo(18.5f, 9f); close()
        }
    }

    val Groups: ImageVector by lazy {
        icon("Groups") {
            moveTo(12f, 12.75f); curveTo(13.63f, 12.75f, 15.07f, 13.14f, 16.24f, 13.65f)
            curveTo(17.32f, 14.13f, 18f, 15.21f, 18f, 16.38f); verticalLineTo(18f); horizontalLineTo(6f)
            verticalLineTo(16.39f); curveTo(6f, 15.21f, 6.68f, 14.13f, 7.76f, 13.66f)
            curveTo(8.93f, 13.14f, 10.37f, 12.75f, 12f, 12.75f); close()
            moveTo(4f, 13f); curveTo(5.1f, 13f, 6f, 12.1f, 6f, 11f)
            curveTo(6f, 9.9f, 5.1f, 9f, 4f, 9f); curveTo(2.9f, 9f, 2f, 9.9f, 2f, 11f)
            curveTo(2f, 12.1f, 2.9f, 13f, 4f, 13f); close()
            moveTo(5.13f, 14.1f); curveTo(4.76f, 14.04f, 4.39f, 14f, 4f, 14f)
            curveTo(3.01f, 14f, 2.07f, 14.21f, 1.22f, 14.58f)
            curveTo(0.48f, 14.9f, 0f, 15.62f, 0f, 16.43f); verticalLineTo(18f); horizontalLineTo(4.5f)
            verticalLineTo(16.39f); curveTo(4.5f, 15.56f, 4.73f, 14.78f, 5.13f, 14.1f); close()
            moveTo(20f, 13f); curveTo(21.1f, 13f, 22f, 12.1f, 22f, 11f)
            curveTo(22f, 9.9f, 21.1f, 9f, 20f, 9f); curveTo(18.9f, 9f, 18f, 9.9f, 18f, 11f)
            curveTo(18f, 12.1f, 18.9f, 13f, 20f, 13f); close()
            moveTo(24f, 16.43f); curveTo(24f, 15.62f, 23.52f, 14.9f, 22.78f, 14.58f)
            curveTo(21.93f, 14.21f, 20.99f, 14f, 20f, 14f)
            curveTo(19.61f, 14f, 19.24f, 14.04f, 18.87f, 14.1f)
            curveTo(19.27f, 14.78f, 19.5f, 15.56f, 19.5f, 16.39f); verticalLineTo(18f); horizontalLineTo(24f); close()
            moveTo(12f, 6f); curveTo(13.66f, 6f, 15f, 7.34f, 15f, 9f)
            curveTo(15f, 10.66f, 13.66f, 12f, 12f, 12f); curveTo(10.34f, 12f, 9f, 10.66f, 9f, 9f)
            curveTo(9f, 7.34f, 10.34f, 6f, 12f, 6f); close()
        }
    }

    val TrendingUp: ImageVector by lazy {
        icon("TrendingUp") {
            moveTo(16f, 6f); lineTo(18.29f, 8.29f); lineTo(13.41f, 13.17f)
            lineTo(9.41f, 9.17f); lineTo(2f, 16.59f); lineTo(3.41f, 18f)
            lineTo(9.41f, 12f); lineTo(13.41f, 16f); lineTo(19.71f, 9.71f)
            lineTo(22f, 12f); verticalLineTo(6f); close()
        }
    }

    val CameraAlt: ImageVector by lazy {
        icon("CameraAlt") {
            moveTo(12f, 8.8f); curveTo(10.23f, 8.8f, 8.8f, 10.23f, 8.8f, 12f)
            curveTo(8.8f, 13.77f, 10.23f, 15.2f, 12f, 15.2f)
            curveTo(13.77f, 15.2f, 15.2f, 13.77f, 15.2f, 12f)
            curveTo(15.2f, 10.23f, 13.77f, 8.8f, 12f, 8.8f); close()
            moveTo(9f, 2f); lineTo(7.17f, 4f); horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f); verticalLineTo(18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(6f)
            curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); horizontalLineTo(16.83f)
            lineTo(15f, 2f); close()
            moveTo(12f, 17f); curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
            curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f); curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
            curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f); close()
        }
    }

    val CenterFocusStrong: ImageVector by lazy {
        icon("CenterFocusStrong") {
            moveTo(12f, 8f); curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f)
            curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f); curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f)
            curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f); close()
            moveTo(5f, 15f); horizontalLineTo(3f); verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(9f); verticalLineTo(19f); horizontalLineTo(5f); close()
            moveTo(5f, 5f); horizontalLineTo(9f); verticalLineTo(3f); horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(9f); horizontalLineTo(5f); close()
            moveTo(19f, 3f); horizontalLineTo(15f); verticalLineTo(5f); horizontalLineTo(19f)
            verticalLineTo(9f); horizontalLineTo(21f); verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(19f, 19f); horizontalLineTo(15f); verticalLineTo(21f); horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(15f); horizontalLineTo(19f); close()
        }
    }

    val FlashOn: ImageVector by lazy {
        icon("FlashOn") {
            moveTo(7f, 2f); verticalLineTo(13f); horizontalLineTo(10f); verticalLineTo(22f)
            lineTo(17f, 10f); horizontalLineTo(13f); lineTo(17f, 2f); close()
        }
    }

    val FlashOff: ImageVector by lazy {
        icon("FlashOff") {
            moveTo(3.27f, 3f); lineTo(2f, 4.27f); lineTo(7f, 9.27f); verticalLineTo(13f)
            horizontalLineTo(10f); verticalLineTo(22f); lineTo(13.58f, 15.86f)
            lineTo(17.73f, 20f); lineTo(19f, 18.73f); close()
            moveTo(17f, 10f); horizontalLineTo(13f); lineTo(17f, 2f); horizontalLineTo(7f)
            verticalLineTo(4.18f); lineTo(15.46f, 12.64f); close()
        }
    }

    val PhotoLibrary: ImageVector by lazy {
        icon("PhotoLibrary") {
            moveTo(22f, 16f); verticalLineTo(4f); curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
            horizontalLineTo(8f); curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f); verticalLineTo(16f)
            curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f); horizontalLineTo(20f)
            curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f); close()
            moveTo(11f, 12f); lineTo(13.03f, 14.71f); lineTo(16f, 11f); lineTo(20f, 16f)
            horizontalLineTo(8f); close()
            moveTo(2f, 6f); verticalLineTo(20f); curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f)
            horizontalLineTo(18f); verticalLineTo(20f); horizontalLineTo(4f); verticalLineTo(6f); close()
        }
    }

    val PictureAsPdf: ImageVector by lazy {
        icon("PictureAsPdf") {
            moveTo(20f, 2f); horizontalLineTo(8f); curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f)
            verticalLineTo(16f); curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f); horizontalLineTo(20f)
            curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f); verticalLineTo(4f)
            curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f); close()
            moveTo(11.5f, 9.5f); curveTo(11.5f, 10.33f, 10.83f, 11f, 10f, 11f)
            horizontalLineTo(9f); verticalLineTo(13f); horizontalLineTo(7.5f); verticalLineTo(7f)
            horizontalLineTo(10f); curveTo(10.83f, 7f, 11.5f, 7.67f, 11.5f, 8.5f); close()
            moveTo(16.5f, 11.5f); curveTo(16.5f, 12.33f, 15.83f, 13f, 15f, 13f)
            horizontalLineTo(12.5f); verticalLineTo(7f); horizontalLineTo(15f)
            curveTo(15.83f, 7f, 16.5f, 7.67f, 16.5f, 8.5f); close()
            moveTo(20.5f, 8.5f); horizontalLineTo(19f); verticalLineTo(9.5f); horizontalLineTo(20.5f)
            verticalLineTo(11f); horizontalLineTo(19f); verticalLineTo(13f); horizontalLineTo(17.5f)
            verticalLineTo(7f); horizontalLineTo(20.5f); close()
            moveTo(9f, 9.5f); horizontalLineTo(10f); verticalLineTo(8.5f); horizontalLineTo(9f); close()
            moveTo(14f, 11.5f); horizontalLineTo(15f); verticalLineTo(8.5f); horizontalLineTo(14f); close()
            moveTo(4f, 6f); horizontalLineTo(2f); verticalLineTo(20f)
            curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f); horizontalLineTo(18f); verticalLineTo(20f)
            horizontalLineTo(4f); close()
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            moveTo(5f, 20f); horizontalLineTo(19f); verticalLineTo(18f); horizontalLineTo(5f); close()
            moveTo(19f, 9f); horizontalLineTo(15f); verticalLineTo(3f); horizontalLineTo(9f)
            verticalLineTo(9f); horizontalLineTo(5f); lineTo(12f, 16f); close()
        }
    }

    val UploadFile: ImageVector by lazy {
        icon("UploadFile") {
            moveTo(14f, 2f); horizontalLineTo(6f); curveTo(4.9f, 2f, 4.01f, 2.9f, 4.01f, 4f)
            lineTo(4f, 20f); curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f); horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(8f); close()
            moveTo(13f, 15f); verticalLineTo(19f); horizontalLineTo(11f); verticalLineTo(15f)
            horizontalLineTo(8f); lineTo(12.01f, 11f); lineTo(16f, 15f); close()
            moveTo(13f, 9f); verticalLineTo(3.5f); lineTo(18.5f, 9f); close()
        }
    }

    val Save: ImageVector by lazy {
        icon("Save") {
            moveTo(17f, 3f); horizontalLineTo(5f); curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f); curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f); horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(7f); close()
            moveTo(12f, 19f); curveTo(10.34f, 19f, 9f, 17.66f, 9f, 16f)
            curveTo(9f, 14.34f, 10.34f, 13f, 12f, 13f); curveTo(13.66f, 13f, 15f, 14.34f, 15f, 16f)
            curveTo(15f, 17.66f, 13.66f, 19f, 12f, 19f); close()
            moveTo(15f, 9f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(15f); close()
        }
    }

    val Key: ImageVector by lazy {
        icon("Key") {
            moveTo(12.65f, 10f); curveTo(11.83f, 7.67f, 9.61f, 6f, 7f, 6f)
            curveTo(3.69f, 6f, 1f, 8.69f, 1f, 12f); curveTo(1f, 15.31f, 3.69f, 18f, 7f, 18f)
            curveTo(9.61f, 18f, 11.83f, 16.33f, 12.65f, 14f); horizontalLineTo(17f)
            verticalLineTo(18f); horizontalLineTo(21f); verticalLineTo(14f)
            horizontalLineTo(23f); verticalLineTo(10f); close()
            moveTo(7f, 14f); curveTo(5.9f, 14f, 5f, 13.1f, 5f, 12f)
            curveTo(5f, 10.9f, 5.9f, 10f, 7f, 10f); curveTo(8.1f, 10f, 9f, 10.9f, 9f, 12f)
            curveTo(9f, 13.1f, 8.1f, 14f, 7f, 14f); close()
        }
    }

    val TableChart: ImageVector by lazy {
        icon("TableChart") {
            moveTo(10f, 10.02f); horizontalLineTo(15f); verticalLineTo(21f); horizontalLineTo(10f); close()
            moveTo(17f, 21f); horizontalLineTo(20f); curveTo(21.1f, 21f, 22f, 20.1f, 22f, 19f)
            verticalLineTo(10f); horizontalLineTo(17f); close()
            moveTo(20f, 3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(8f); horizontalLineTo(22f); verticalLineTo(5f)
            curveTo(22f, 3.9f, 21.1f, 3f, 20f, 3f); close()
            moveTo(3f, 19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(8f); verticalLineTo(10f); horizontalLineTo(3f); close()
        }
    }

    val Tune: ImageVector by lazy {
        icon("Tune") {
            moveTo(3f, 17f); verticalLineTo(19f); horizontalLineTo(9f); verticalLineTo(17f); close()
            moveTo(3f, 5f); verticalLineTo(7f); horizontalLineTo(13f); verticalLineTo(5f); close()
            moveTo(13f, 21f); verticalLineTo(19f); horizontalLineTo(21f); verticalLineTo(17f)
            horizontalLineTo(13f); verticalLineTo(15f); horizontalLineTo(11f); verticalLineTo(21f); close()
            moveTo(7f, 9f); verticalLineTo(11f); horizontalLineTo(3f); verticalLineTo(13f)
            horizontalLineTo(7f); verticalLineTo(15f); horizontalLineTo(9f); verticalLineTo(9f); close()
            moveTo(21f, 13f); verticalLineTo(11f); horizontalLineTo(11f); verticalLineTo(13f); close()
            moveTo(15f, 9f); horizontalLineTo(17f); verticalLineTo(7f); horizontalLineTo(21f)
            verticalLineTo(5f); horizontalLineTo(17f); verticalLineTo(3f); horizontalLineTo(15f); close()
        }
    }

    val School: ImageVector by lazy {
        icon("School") {
            moveTo(5f, 13.18f); verticalLineTo(17.18f); lineTo(12f, 21f); lineTo(19f, 17.18f)
            verticalLineTo(13.18f); lineTo(12f, 17f); close()
            moveTo(12f, 3f); lineTo(1f, 9f); lineTo(12f, 15f); lineTo(21f, 10.09f)
            verticalLineTo(17f); horizontalLineTo(23f); verticalLineTo(9f); close()
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            moveTo(12f, 1f); lineTo(3f, 5f); verticalLineTo(11f)
            curveTo(3f, 16.55f, 6.84f, 21.74f, 12f, 23f)
            curveTo(17.16f, 21.74f, 21f, 16.55f, 21f, 11f); verticalLineTo(5f); close()
        }
    }

    val Backup: ImageVector by lazy {
        icon("Backup") {
            moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
            curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
            curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
            curveTo(0f, 17.31f, 2.69f, 20f, 6f, 20f); horizontalLineTo(19f)
            curveTo(21.76f, 20f, 24f, 17.76f, 24f, 15f)
            curveTo(24f, 12.36f, 21.95f, 10.22f, 19.35f, 10.04f); close()
            moveTo(14f, 13f); verticalLineTo(17f); horizontalLineTo(10f); verticalLineTo(13f)
            horizontalLineTo(7f); lineTo(12f, 8f); lineTo(17f, 13f); close()
        }
    }

    val Restore: ImageVector by lazy {
        icon("Restore") {
            moveTo(13f, 3f); curveTo(8.03f, 3f, 4f, 7.03f, 4f, 12f); horizontalLineTo(1f)
            lineTo(4.89f, 15.89f); lineTo(4.96f, 16.03f); lineTo(9f, 12f); horizontalLineTo(6f)
            curveTo(6f, 8.13f, 9.13f, 5f, 13f, 5f); curveTo(16.87f, 5f, 20f, 8.13f, 20f, 12f)
            curveTo(20f, 15.87f, 16.87f, 19f, 13f, 19f)
            curveTo(11.07f, 19f, 9.32f, 18.21f, 8.06f, 16.94f)
            lineTo(6.64f, 18.36f); curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f)
            curveTo(17.97f, 21f, 22f, 16.97f, 22f, 12f); curveTo(22f, 7.03f, 17.97f, 3f, 13f, 3f); close()
            moveTo(12f, 8f); verticalLineTo(13f); lineTo(16.28f, 15.54f); lineTo(17f, 14.33f)
            lineTo(13.5f, 12.25f); verticalLineTo(8f); close()
        }
    }

    val Android: ImageVector by lazy {
        icon("Android") {
            moveTo(17.6f, 9.48f); lineTo(19.44f, 6.3f)
            curveTo(19.6f, 6.03f, 19.5f, 5.68f, 19.23f, 5.52f)
            curveTo(18.96f, 5.36f, 18.61f, 5.46f, 18.45f, 5.73f)
            lineTo(16.59f, 8.95f); curveTo(15.2f, 8.32f, 13.64f, 7.97f, 12f, 7.97f)
            curveTo(10.36f, 7.97f, 8.8f, 8.32f, 7.41f, 8.95f)
            lineTo(5.55f, 5.73f); curveTo(5.39f, 5.46f, 5.04f, 5.36f, 4.77f, 5.52f)
            curveTo(4.5f, 5.68f, 4.4f, 6.03f, 4.56f, 6.3f)
            lineTo(6.4f, 9.48f); curveTo(3.3f, 11.25f, 1.28f, 14.44f, 1f, 18.14f)
            horizontalLineTo(23f); curveTo(22.72f, 14.44f, 20.7f, 11.25f, 17.6f, 9.48f); close()
            moveTo(7f, 15.25f); curveTo(6.31f, 15.25f, 5.75f, 14.69f, 5.75f, 14f)
            curveTo(5.75f, 13.31f, 6.31f, 12.75f, 7f, 12.75f)
            curveTo(7.69f, 12.75f, 8.25f, 13.31f, 8.25f, 14f)
            curveTo(8.25f, 14.69f, 7.69f, 15.25f, 7f, 15.25f); close()
            moveTo(17f, 15.25f); curveTo(16.31f, 15.25f, 15.75f, 14.69f, 15.75f, 14f)
            curveTo(15.75f, 13.31f, 16.31f, 12.75f, 17f, 12.75f)
            curveTo(17.69f, 12.75f, 18.25f, 13.31f, 18.25f, 14f)
            curveTo(18.25f, 14.69f, 17.69f, 15.25f, 17f, 15.25f); close()
        }
    }
}
