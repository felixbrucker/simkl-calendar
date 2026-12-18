package com.felixbrucker.simklcalendar.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("CheckReturnValue")
val EmergencyHome: ImageVector
    get() {
        if (_emergency_home != null) {
            return _emergency_home!!
        }
        _emergency_home =
            ImageVector.Builder(
                name = "emergency_home",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            )
                .apply {
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero,
                    ) {
                        moveTo(11.24f, 21.88f)
                        quadTo(10.88f, 21.73f, 10.58f, 21.45f)
                        lineTo(2.55f, 13.43f)
                        quadTo(2.28f, 13.13f, 2.13f, 12.76f)
                        reflectiveQuadTo(1.98f, 12f)
                        reflectiveQuadTo(2.13f, 11.23f)
                        reflectiveQuadTo(2.55f, 10.58f)
                        lineTo(10.58f, 2.55f)
                        quadToRelative(0.3f, -0.3f, 0.66f, -0.44f)
                        reflectiveQuadTo(12f, 1.97f)
                        reflectiveQuadToRelative(0.78f, 0.14f)
                        reflectiveQuadToRelative(0.65f, 0.44f)
                        lineToRelative(8.03f, 8.03f)
                        quadToRelative(0.3f, 0.28f, 0.44f, 0.65f)
                        reflectiveQuadTo(22.03f, 12f)
                        reflectiveQuadToRelative(-0.14f, 0.76f)
                        reflectiveQuadToRelative(-0.44f, 0.66f)
                        lineToRelative(-8.03f, 8.03f)
                        quadToRelative(-0.28f, 0.28f, -0.65f, 0.43f)
                        reflectiveQuadTo(12f, 22.03f)
                        reflectiveQuadTo(11.24f, 21.88f)
                        close()
                        moveTo(12f, 20.02f)
                        lineTo(20.03f, 12f)
                        lineTo(12f, 3.97f)
                        lineTo(3.98f, 12f)
                        lineTo(12f, 20.02f)
                        close()
                        moveTo(11f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineTo(7f)
                        horizontalLineTo(11f)
                        verticalLineToRelative(6f)
                        close()
                        moveToRelative(1.71f, 2.71f)
                        quadTo(13f, 15.43f, 13f, 15f)
                        reflectiveQuadTo(12.71f, 14.29f)
                        reflectiveQuadTo(12f, 14f)
                        reflectiveQuadToRelative(-0.71f, 0.29f)
                        reflectiveQuadTo(11f, 15f)
                        reflectiveQuadToRelative(0.29f, 0.71f)
                        reflectiveQuadTo(12f, 16f)
                        reflectiveQuadToRelative(0.71f, -0.29f)
                        close()
                        moveTo(12f, 12f)
                        close()
                    }
                }
                .build()
        return _emergency_home!!
    }

private var _emergency_home: ImageVector? = null
