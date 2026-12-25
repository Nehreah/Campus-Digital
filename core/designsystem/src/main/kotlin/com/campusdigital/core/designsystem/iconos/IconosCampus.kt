package com.campusdigital.core.designsystem.iconos

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Glifos geométricos propios y locales. Se construye únicamente el icono solicitado.
 * Mantienen la interfaz ImageVector y respetan el tint del componente Material.
 */
object IconosCampus {
    private fun icono(nombre: String, datos: String, espejo: Boolean = false): ImageVector =
        ImageVector.Builder(name = nombre, defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f, autoMirror = espejo)
            .addPath(
                pathData = PathParser().parsePathString(datos).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()

    val ArrowBack by lazy { icono("ArrowBack", "M19 12 H5 M11 6 L5 12 L11 18", true) }
    val Assignment by lazy { icono("Assignment", "M8 5 H5 V21 H19 V5 H16 M9 3 H15 V7 H9 Z M8 11 H16 M8 15 H16 M8 18 H13", true) }
    val KeyboardArrowLeft by lazy { icono("KeyboardArrowLeft", "M15 5 L8 12 L15 19", true) }
    val KeyboardArrowRight by lazy { icono("KeyboardArrowRight", "M9 5 L16 12 L9 19", true) }
    val BluetoothSearching by lazy { icono("BluetoothSearching", "M10 3 L15 7 L5 17 M10 21 L15 17 L5 7 M10 3 V21 M17 9 Q20 12 17 15 M20 6 Q25 12 20 18", true) }
    val AttachFile by lazy { icono("AttachFile", "M10 16 L17 9 C20 6 16 2 13 5 L5 13 C0 18 7 24 12 19 L20 11 M9 15 L15 9", false) }
    val Add by lazy { icono("Add", "M12 5 V19 M5 12 H19") }
    val Check by lazy { icono("Check", "M4 12 L9 17 L20 6") }
    val Download by lazy { icono("Download", "M12 3 V15 M7 10 L12 15 L17 10 M4 17 V21 H20 V17") }
    val Groups by lazy { icono("Groups", "M12 5 A3 3 0 1 0 12 11 A3 3 0 1 0 12 5 M7 20 V17 Q7 13 12 13 Q17 13 17 17 V20 Z M6 5 A2.5 2.5 0 0 0 4 10 M18 5 A2.5 2.5 0 0 1 20 10 M5 13 Q2 14 2 18 H5 M19 13 Q22 14 22 18 H19") }
    val History by lazy { icono("History", "M4 10 A8 8 0 1 1 5 17 M4 5 V10 H9 M12 7 V12 L16 14") }
    val Info by lazy { icono("Info", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M12 11 V17 M12 7.5 V8") }
    val Map by lazy { icono("Map", "M3 6 L9 3 L15 6 L21 3 V18 L15 21 L9 18 L3 21 Z M9 3 V18 M15 6 V21") }
    val Person by lazy { icono("Person", "M12 4 A4 4 0 1 0 12 12 A4 4 0 1 0 12 4 M4 21 V19 Q4 14 12 14 Q20 14 20 19 V21 Z") }
    val Place by lazy { icono("Place", "M12 21 C9 17 5 13 5 10 A7 7 0 0 1 19 10 C19 13 15 17 12 21 Z M12 7 A3 3 0 1 0 12 13 A3 3 0 1 0 12 7") }
    val School by lazy { icono("School", "M2 8 L12 3 L22 8 L12 13 Z M6 10 V16 Q12 21 18 16 V10 M21 9 V16") }
    val Bluetooth by lazy { icono("Bluetooth", "M10 3 L16 8 L5 17 M10 21 L16 16 L5 7 M10 3 V21") }
    val CheckCircle by lazy { icono("CheckCircle", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M7 12 L10 15 L17 8") }
    val ExpandLess by lazy { icono("ExpandLess", "M5 15 L12 8 L19 15") }
    val ExpandMore by lazy { icono("ExpandMore", "M5 9 L12 16 L19 9") }
    val QrCode2 by lazy { icono("QrCode2", "M3 3 H8 V8 H3 Z M16 3 H21 V8 H16 Z M3 16 H8 V21 H3 Z M12 3 V8 H14 M3 12 H8 M12 12 H16 V16 H21 M12 17 V21 H16 M19 11 H21 M21 19 V21 H19") }
    val Refresh by lazy { icono("Refresh", "M20 11 A8 8 0 1 0 18 18 M20 4 V11 H13") }
    val Settings by lazy { icono("Settings", "M10 3 H14 L15 6 L18 7 L21 10 V14 L18 17 L15 18 L14 21 H10 L9 18 L6 17 L3 14 V10 L6 7 L9 6 Z M12 9 A3 3 0 1 0 12 15 A3 3 0 1 0 12 9") }
    val Share by lazy { icono("Share", "M7 11 L17 6 M7 13 L17 18 M5 9 A3 3 0 1 0 5 15 A3 3 0 1 0 5 9 M19 3 A3 3 0 1 0 19 9 A3 3 0 1 0 19 3 M19 15 A3 3 0 1 0 19 21 A3 3 0 1 0 19 15") }
    val Edit by lazy { icono("Edit", "M4 20 H8 L19 9 L15 5 L4 16 Z M13 7 L17 11") }
    val CalendarMonth by lazy { icono("CalendarMonth", "M4 6 H20 V20 H4 Z M8 3 V7 M16 3 V7 M4 10 H20 M8 14 H9 M12 14 H13 M16 14 H17 M8 17 H9 M12 17 H13") }
    val Badge by lazy { icono("Badge", "M3 6 H21 V18 H3 Z M7 11 A2 2 0 1 0 7 15 A2 2 0 1 0 7 11 M13 10 H18 M13 14 H17") }
    val Image by lazy { icono("Image", "M4 5 H20 V19 H4 Z M8 10 A1.5 1.5 0 1 0 8 13 A1.5 1.5 0 1 0 8 10 M5 17 L10 12 L14 16 L17 13 L20 17") }
    val Code by lazy { icono("Code", "M8 7 L3 12 L8 17 M16 7 L21 12 L16 17 M14 5 L10 19") }
    val Science by lazy { icono("Science", "M9 3 H15 M10 3 V9 L5 18 Q4 20 6 20 H18 Q20 20 19 18 L14 9 V3 M7 15 H17") }
    val Eco by lazy { icono("Eco", "M5 19 C5 10 11 5 20 5 C20 14 15 19 6 19 Z M5 19 L13 11") }
    val Calculate by lazy { icono("Calculate", "M5 3 H19 V21 H5 Z M8 7 H16 M8 12 H10 M14 12 H16 M8 16 H10 M14 16 H16") }
    val Block by lazy { icono("Block", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M6 18 L18 6") }
    val BarChart by lazy { icono("BarChart", "M5 20 V13 M12 20 V6 M19 20 V10 M3 20 H21") }
    val Security by lazy { icono("Security", "M12 3 L4 7 V12 C4 17 8 20 12 21 C16 20 20 17 20 12 V7 Z M9 12 L11 14 L15 10") }
    val Schedule by lazy { icono("Schedule", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M12 7 V12 L15 14") }
    val Description by lazy { icono("Description", "M6 3 H14 L19 8 V21 H6 Z M14 3 V8 H19 M9 13 H16 M9 17 H14") }
}
