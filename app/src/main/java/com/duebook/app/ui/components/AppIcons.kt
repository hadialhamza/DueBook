package com.duebook.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight local definitions for the 28 rounded Material icons used in DueBook,
 * replacing the 83 MB material-icons-extended JAR (11,400+ unused icon classes).
 */
object AppIcons {

    private var _arrowForwardIos: ImageVector? = null
    val ArrowForwardIos: ImageVector
        get() {
            if (_arrowForwardIos != null) return _arrowForwardIos!!
            _arrowForwardIos = ImageVector.Builder(
                name = "Rounded.ArrowForwardIos",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f, autoMirror = true
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(7.38f, 21.01f)
                    curveToRelative(0.49f, 0.49f, 1.28f, 0.49f, 1.77f, 0f)
                    lineToRelative(8.31f, -8.31f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(9.15f, 2.98f)
                    curveToRelative(-0.49f, -0.49f, -1.28f, -0.49f, -1.77f, 0f)
                    reflectiveCurveToRelative(-0.49f, 1.28f, 0f, 1.77f)
                    lineTo(14.62f, 12f)
                    lineToRelative(-7.25f, 7.25f)
                    curveToRelative(-0.48f, 0.48f, -0.48f, 1.28f, 0.01f, 1.76f)
                    close()
                }
            }.build()
            return _arrowForwardIos!!
        }

    private var _backspace: ImageVector? = null
    val Backspace: ImageVector
        get() {
            if (_backspace != null) return _backspace!!
            _backspace = ImageVector.Builder(
                name = "Rounded.Backspace",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f, autoMirror = true
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(22f, 3f)
                    lineTo(7f, 3f)
                    curveToRelative(-0.69f, 0f, -1.23f, 0.35f, -1.59f, 0.88f)
                    lineTo(0.37f, 11.45f)
                    curveToRelative(-0.22f, 0.34f, -0.22f, 0.77f, 0f, 1.11f)
                    lineToRelative(5.04f, 7.56f)
                    curveToRelative(0.36f, 0.52f, 0.9f, 0.88f, 1.59f, 0.88f)
                    horizontalLineToRelative(15f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(24f, 5f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(18.3f, 16.3f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    lineTo(14f, 13.41f)
                    lineToRelative(-2.89f, 2.89f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    lineTo(12.59f, 12f)
                    lineTo(9.7f, 9.11f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    lineTo(14f, 10.59f)
                    lineToRelative(2.89f, -2.89f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                    lineTo(15.41f, 12f)
                    lineToRelative(2.89f, 2.89f)
                    curveToRelative(0.38f, 0.38f, 0.38f, 1.02f, 0f, 1.41f)
                    close()
                }
            }.build()
            return _backspace!!
        }

    private var _logout: ImageVector? = null
    val Logout: ImageVector
        get() {
            if (_logout != null) return _logout!!
            _logout = ImageVector.Builder(
                name = "Rounded.Logout",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f, autoMirror = true
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(5f, 5f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(5f)
                    curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                    verticalLineToRelative(14f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(5f)
                    verticalLineTo(5f)
                    close()
                }
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(20.65f, 11.65f)
                    lineToRelative(-2.79f, -2.79f)
                    curveTo(17.54f, 8.54f, 17f, 8.76f, 17f, 9.21f)
                    verticalLineTo(11f)
                    horizontalLineToRelative(-7f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(7f)
                    verticalLineToRelative(1.79f)
                    curveToRelative(0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                    lineToRelative(2.79f, -2.79f)
                    curveTo(20.84f, 12.16f, 20.84f, 11.84f, 20.65f, 11.65f)
                    close()
                }
            }.build()
            return _logout!!
        }

    private var _sort: ImageVector? = null
    val Sort: ImageVector
        get() {
            if (_sort != null) return _sort!!
            _sort = ImageVector.Builder(
                name = "Rounded.Sort",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f, autoMirror = true
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(4f, 18f)
                    horizontalLineToRelative(4f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineTo(4f, 16f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(3f, 7f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(16f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineTo(4f, 6f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    close()
                    moveTo(4f, 13f)
                    horizontalLineToRelative(10f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineTo(4f, 11f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    close()
                }
            }.build()
            return _sort!!
        }

    private var _accountBalanceWallet: ImageVector? = null
    val AccountBalanceWallet: ImageVector
        get() {
            if (_accountBalanceWallet != null) return _accountBalanceWallet!!
            _accountBalanceWallet = ImageVector.Builder(
                name = "Rounded.AccountBalanceWallet",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(10f, 16f)
                    lineTo(10f, 8f)
                    curveToRelative(0f, -1.1f, 0.89f, -2f, 2f, -2f)
                    horizontalLineToRelative(9f)
                    lineTo(21f, 5f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    lineTo(5f, 3f)
                    curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(14f)
                    curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineToRelative(-1f)
                    horizontalLineToRelative(-9f)
                    curveToRelative(-1.11f, 0f, -2f, -0.9f, -2f, -2f)
                    close()
                    moveTo(13f, 8f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(6f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(9f)
                    lineTo(22f, 8f)
                    horizontalLineToRelative(-9f)
                    close()
                    moveTo(16f, 13.5f)
                    curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
                    close()
                }
            }.build()
            return _accountBalanceWallet!!
        }

    private var _addCircleOutline: ImageVector? = null
    val AddCircleOutline: ImageVector
        get() {
            if (_addCircleOutline != null) return _addCircleOutline!!
            _addCircleOutline = ImageVector.Builder(
                name = "Rounded.AddCircleOutline",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(12f, 7f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(3f)
                    lineTo(8f, 11f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(3f)
                    verticalLineToRelative(3f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-3f)
                    horizontalLineToRelative(3f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-3f)
                    lineTo(13f, 8f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    close()
                    moveTo(12f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                    reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                    reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                    close()
                    moveTo(12f, 20f)
                    curveToRelative(-4.41f, 0f, -8f, -3.59f, -8f, -8f)
                    reflectiveCurveToRelative(3.59f, -8f, 8f, -8f)
                    reflectiveCurveToRelative(8f, 3.59f, 8f, 8f)
                    reflectiveCurveToRelative(-3.59f, 8f, -8f, 8f)
                    close()
                }
            }.build()
            return _addCircleOutline!!
        }

    private var _arrowDownward: ImageVector? = null
    val ArrowDownward: ImageVector
        get() {
            if (_arrowDownward != null) return _arrowDownward!!
            _arrowDownward = ImageVector.Builder(
                name = "Rounded.ArrowDownward",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(11f, 5f)
                    verticalLineToRelative(11.17f)
                    lineToRelative(-4.88f, -4.88f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.42f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(6.59f, 6.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(6.59f, -6.59f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineTo(13f, 16.17f)
                    verticalLineTo(5f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    close()
                }
            }.build()
            return _arrowDownward!!
        }

    private var _arrowUpward: ImageVector? = null
    val ArrowUpward: ImageVector
        get() {
            if (_arrowUpward != null) return _arrowUpward!!
            _arrowUpward = ImageVector.Builder(
                name = "Rounded.ArrowUpward",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(13f, 19f)
                    verticalLineTo(7.83f)
                    lineToRelative(4.88f, 4.88f)
                    curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.42f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineToRelative(-6.59f, -6.59f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-6.6f, 6.58f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(11f, 7.83f)
                    verticalLineTo(19f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    close()
                }
            }.build()
            return _arrowUpward!!
        }

    private var _bolt: ImageVector? = null
    val Bolt: ImageVector
        get() {
            if (_bolt != null) return _bolt!!
            _bolt = ImageVector.Builder(
                name = "Rounded.Bolt",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(10.67f, 21f)
                    lineTo(10.67f, 21f)
                    curveToRelative(-0.35f, 0f, -0.62f, -0.31f, -0.57f, -0.66f)
                    lineTo(11f, 14f)
                    horizontalLineTo(7.5f)
                    curveToRelative(-0.88f, 0f, -0.33f, -0.75f, -0.31f, -0.78f)
                    curveToRelative(1.26f, -2.23f, 3.15f, -5.53f, 5.65f, -9.93f)
                    curveToRelative(0.1f, -0.18f, 0.3f, -0.29f, 0.5f, -0.29f)
                    horizontalLineToRelative(0f)
                    curveToRelative(0.35f, 0f, 0.62f, 0.31f, 0.57f, 0.66f)
                    lineTo(13.01f, 10f)
                    horizontalLineToRelative(3.51f)
                    curveToRelative(0.4f, 0f, 0.62f, 0.19f, 0.4f, 0.66f)
                    curveToRelative(-3.29f, 5.74f, -5.2f, 9.09f, -5.75f, 10.05f)
                    curveTo(11.07f, 20.89f, 10.88f, 21f, 10.67f, 21f)
                    close()
                }
            }.build()
            return _bolt!!
        }

    private var _brightnessAuto: ImageVector? = null
    val BrightnessAuto: ImageVector
        get() {
            if (_brightnessAuto != null) return _brightnessAuto!!
            _brightnessAuto = ImageVector.Builder(
                name = "Rounded.BrightnessAuto",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(10.85f, 12.65f)
                    horizontalLineToRelative(2.3f)
                    lineTo(12f, 9f)
                    lineToRelative(-1.15f, 3.65f)
                    close()
                    moveTo(20f, 8.69f)
                    lineTo(20f, 6f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    horizontalLineToRelative(-2.69f)
                    lineToRelative(-1.9f, -1.9f)
                    curveToRelative(-0.78f, -0.78f, -2.05f, -0.78f, -2.83f, 0f)
                    lineTo(8.69f, 4f)
                    lineTo(6f, 4f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(2.69f)
                    lineToRelative(-1.9f, 1.9f)
                    curveToRelative(-0.78f, 0.78f, -0.78f, 2.05f, 0f, 2.83f)
                    lineToRelative(1.9f, 1.9f)
                    lineTo(4f, 18f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(2.69f)
                    lineToRelative(1.9f, 1.9f)
                    curveToRelative(0.78f, 0.78f, 2.05f, 0.78f, 2.83f, 0f)
                    lineToRelative(1.9f, -1.9f)
                    lineTo(18f, 20f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineToRelative(-2.69f)
                    lineToRelative(1.9f, -1.9f)
                    curveToRelative(0.78f, -0.78f, 0.78f, -2.05f, 0f, -2.83f)
                    lineTo(20f, 8.69f)
                    close()
                    moveTo(14.09f, 15.4f)
                    lineTo(13.6f, 14f)
                    horizontalLineToRelative(-3.2f)
                    lineToRelative(-0.49f, 1.4f)
                    curveToRelative(-0.13f, 0.36f, -0.46f, 0.6f, -0.84f, 0.6f)
                    curveToRelative(-0.62f, 0f, -1.05f, -0.61f, -0.84f, -1.19f)
                    lineToRelative(2.44f, -6.86f)
                    curveToRelative(0.2f, -0.57f, 0.73f, -0.95f, 1.33f, -0.95f)
                    curveToRelative(0.6f, 0f, 1.13f, 0.38f, 1.34f, 0.94f)
                    lineToRelative(2.44f, 6.86f)
                    curveToRelative(0.21f, 0.58f, -0.22f, 1.19f, -0.84f, 1.19f)
                    curveToRelative(-0.39f, 0.01f, -0.72f, -0.23f, -0.85f, -0.59f)
                    close()
                }
            }.build()
            return _brightnessAuto!!
        }

    private var _calculate: ImageVector? = null
    val Calculate: ImageVector
        get() {
            if (_calculate != null) return _calculate!!
            _calculate = ImageVector.Builder(
                name = "Rounded.Calculate",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(19f, 3f)
                    horizontalLineTo(5f)
                    curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                    verticalLineToRelative(14f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineTo(5f)
                    curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                    close()
                    moveTo(13.56f, 6.53f)
                    lineTo(13.56f, 6.53f)
                    curveToRelative(0.29f, -0.29f, 0.77f, -0.29f, 1.06f, 0f)
                    lineToRelative(0.88f, 0.88f)
                    lineToRelative(0.88f, -0.88f)
                    curveToRelative(0.29f, -0.29f, 0.77f, -0.29f, 1.06f, 0f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.29f, 0.29f, 0.29f, 0.77f, 0f, 1.06f)
                    lineToRelative(-0.88f, 0.88f)
                    lineToRelative(0.88f, 0.88f)
                    curveToRelative(0.29f, 0.29f, 0.29f, 0.77f, 0f, 1.06f)
                    verticalLineToRelative(0f)
                    curveToRelative(-0.29f, 0.29f, -0.77f, 0.29f, -1.06f, 0f)
                    lineTo(15.5f, 9.54f)
                    lineToRelative(-0.88f, 0.88f)
                    curveToRelative(-0.29f, 0.29f, -0.77f, 0.29f, -1.06f, 0f)
                    lineToRelative(0f, 0f)
                    curveToRelative(-0.29f, -0.29f, -0.29f, -0.77f, 0f, -1.06f)
                    lineToRelative(0.88f, -0.88f)
                    lineToRelative(-0.88f, -0.88f)
                    curveTo(13.26f, 7.3f, 13.26f, 6.82f, 13.56f, 6.53f)
                    close()
                    moveTo(7f, 7.72f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, 0.41f, -0.34f, 0.75f, -0.75f, 0.75f)
                    horizontalLineTo(7f)
                    curveToRelative(-0.41f, 0f, -0.75f, -0.34f, -0.75f, -0.75f)
                    verticalLineToRelative(0f)
                    curveTo(6.25f, 8.06f, 6.59f, 7.72f, 7f, 7.72f)
                    close()
                    moveTo(10.75f, 16f)
                    horizontalLineTo(9.5f)
                    verticalLineToRelative(1.25f)
                    curveTo(9.5f, 17.66f, 9.16f, 18f, 8.75f, 18f)
                    horizontalLineToRelative(0f)
                    curveTo(8.34f, 18f, 8f, 17.66f, 8f, 17.25f)
                    verticalLineTo(16f)
                    horizontalLineTo(6.75f)
                    curveTo(6.34f, 16f, 6f, 15.66f, 6f, 15.25f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineTo(8f)
                    verticalLineToRelative(-1.25f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(0f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(1.25f)
                    horizontalLineToRelative(1.25f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0f)
                    curveTo(11.5f, 15.66f, 11.16f, 16f, 10.75f, 16f)
                    close()
                    moveTo(17.25f, 17.25f)
                    horizontalLineToRelative(-3.5f)
                    curveToRelative(-0.41f, 0f, -0.75f, -0.34f, -0.75f, -0.75f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    lineToRelative(0f, 0f)
                    curveTo(18f, 16.91f, 17.66f, 17.25f, 17.25f, 17.25f)
                    close()
                    moveTo(17.25f, 14.75f)
                    horizontalLineToRelative(-3.5f)
                    curveTo(13.34f, 14.75f, 13f, 14.41f, 13f, 14f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0f)
                    curveTo(18f, 14.41f, 17.66f, 14.75f, 17.25f, 14.75f)
                    close()
                }
            }.build()
            return _calculate!!
        }

    private var _calendarToday: ImageVector? = null
    val CalendarToday: ImageVector
        get() {
            if (_calendarToday != null) return _calendarToday!!
            _calendarToday = ImageVector.Builder(
                name = "Rounded.CalendarToday",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(20f, 3f)
                    horizontalLineToRelative(-1f)
                    lineTo(19f, 2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(1f)
                    lineTo(7f, 3f)
                    lineTo(7f, 2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(1f)
                    lineTo(4f, 3f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(16f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(16f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(22f, 5f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(19f, 21f)
                    lineTo(5f, 21f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    lineTo(4f, 8f)
                    horizontalLineToRelative(16f)
                    verticalLineToRelative(12f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    close()
                }
            }.build()
            return _calendarToday!!
        }

    private var _checkCircleOutline: ImageVector? = null
    val CheckCircleOutline: ImageVector
        get() {
            if (_checkCircleOutline != null) return _checkCircleOutline!!
            _checkCircleOutline = ImageVector.Builder(
                name = "Rounded.CheckCircleOutline",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(12f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                    reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                    reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                    close()
                    moveTo(12f, 20f)
                    curveToRelative(-4.41f, 0f, -8f, -3.59f, -8f, -8f)
                    reflectiveCurveToRelative(3.59f, -8f, 8f, -8f)
                    reflectiveCurveToRelative(8f, 3.59f, 8f, 8f)
                    reflectiveCurveToRelative(-3.59f, 8f, -8f, 8f)
                    close()
                    moveTo(15.88f, 8.29f)
                    lineTo(10f, 14.17f)
                    lineToRelative(-1.88f, -1.88f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(2.59f, 2.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(17.3f, 9.7f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.42f, 0f)
                    close()
                }
            }.build()
            return _checkCircleOutline!!
        }

    private var _cloudDone: ImageVector? = null
    val CloudDone: ImageVector
        get() {
            if (_cloudDone != null) return _cloudDone!!
            _cloudDone = ImageVector.Builder(
                name = "Rounded.CloudDone",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(19.35f, 10.04f)
                    curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
                    curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
                    curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
                    curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f)
                    horizontalLineToRelative(13f)
                    curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f)
                    curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
                    close()
                    moveTo(10.71f, 16.29f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    lineTo(7.2f, 14.2f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    lineTo(10f, 14.18f)
                    lineToRelative(4.48f, -4.48f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(-5.18f, 5.18f)
                    close()
                }
            }.build()
            return _cloudDone!!
        }

    private var _darkMode: ImageVector? = null
    val DarkMode: ImageVector
        get() {
            if (_darkMode != null) return _darkMode!!
            _darkMode = ImageVector.Builder(
                name = "Rounded.DarkMode",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(11.01f, 3.05f)
                    curveTo(6.51f, 3.54f, 3f, 7.36f, 3f, 12f)
                    curveToRelative(0f, 4.97f, 4.03f, 9f, 9f, 9f)
                    curveToRelative(4.63f, 0f, 8.45f, -3.5f, 8.95f, -8f)
                    curveToRelative(0.09f, -0.79f, -0.78f, -1.42f, -1.54f, -0.95f)
                    curveToRelative(-0.84f, 0.54f, -1.84f, 0.85f, -2.91f, 0.85f)
                    curveToRelative(-2.98f, 0f, -5.4f, -2.42f, -5.4f, -5.4f)
                    curveToRelative(0f, -1.06f, 0.31f, -2.06f, 0.84f, -2.89f)
                    curveTo(12.39f, 3.94f, 11.9f, 2.98f, 11.01f, 3.05f)
                    close()
                }
            }.build()
            return _darkMode!!
        }

    private var _deleteOutline: ImageVector? = null
    val DeleteOutline: ImageVector
        get() {
            if (_deleteOutline != null) return _deleteOutline!!
            _deleteOutline = ImageVector.Builder(
                name = "Rounded.DeleteOutline",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(6f, 19f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(8f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(18f, 9f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    lineTo(8f, 7f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(10f)
                    close()
                    moveTo(9f, 9f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    lineTo(9f, 19f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(-8f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(15.5f, 4f)
                    lineToRelative(-0.71f, -0.71f)
                    curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                    lineTo(9.91f, 3f)
                    curveToRelative(-0.26f, 0f, -0.52f, 0.11f, -0.7f, 0.29f)
                    lineTo(8.5f, 4f)
                    lineTo(6f, 4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(12f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-2.5f)
                    close()
                }
            }.build()
            return _deleteOutline!!
        }

    private var _doneAll: ImageVector? = null
    val DoneAll: ImageVector
        get() {
            if (_doneAll != null) return _doneAll!!
            _doneAll = ImageVector.Builder(
                name = "Rounded.DoneAll",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(17.3f, 6.3f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-5.64f, 5.64f)
                    lineToRelative(1.41f, 1.41f)
                    lineTo(17.3f, 7.7f)
                    curveToRelative(0.38f, -0.38f, 0.38f, -1.02f, 0f, -1.4f)
                    close()
                    moveTo(21.54f, 6.29f)
                    lineToRelative(-9.88f, 9.88f)
                    lineToRelative(-3.48f, -3.47f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(4.18f, 4.18f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(22.95f, 7.71f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    horizontalLineToRelative(-0.01f)
                    curveToRelative(-0.38f, -0.4f, -1.01f, -0.4f, -1.4f, -0.01f)
                    close()
                    moveTo(1.12f, 14.12f)
                    lineTo(5.3f, 18.3f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(0.7f, -0.7f)
                    lineToRelative(-4.88f, -4.9f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.42f)
                    close()
                }
            }.build()
            return _doneAll!!
        }

    private var _lightMode: ImageVector? = null
    val LightMode: ImageVector
        get() {
            if (_lightMode != null) return _lightMode!!
            _lightMode = ImageVector.Builder(
                name = "Rounded.LightMode",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(12f, 7f)
                    curveToRelative(-2.76f, 0f, -5f, 2.24f, -5f, 5f)
                    reflectiveCurveToRelative(2.24f, 5f, 5f, 5f)
                    reflectiveCurveToRelative(5f, -2.24f, 5f, -5f)
                    reflectiveCurveTo(14.76f, 7f, 12f, 7f)
                    lineTo(12f, 7f)
                    close()
                    moveTo(2f, 13f)
                    lineToRelative(2f, 0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineToRelative(-2f, 0f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveTo(1.45f, 13f, 2f, 13f)
                    close()
                    moveTo(20f, 13f)
                    lineToRelative(2f, 0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineToRelative(-2f, 0f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveTo(19.45f, 13f, 20f, 13f)
                    close()
                    moveTo(11f, 2f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    verticalLineTo(2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveTo(11f, 1.45f, 11f, 2f)
                    close()
                    moveTo(11f, 20f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    curveTo(11.45f, 19f, 11f, 19.45f, 11f, 20f)
                    close()
                    moveTo(5.99f, 4.58f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                    lineToRelative(1.06f, 1.06f)
                    curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0f)
                    reflectiveCurveToRelative(0.39f, -1.03f, 0f, -1.41f)
                    lineTo(5.99f, 4.58f)
                    close()
                    moveTo(18.36f, 16.95f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                    lineToRelative(1.06f, 1.06f)
                    curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                    lineTo(18.36f, 16.95f)
                    close()
                    moveTo(19.42f, 5.99f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                    lineToRelative(-1.06f, 1.06f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                    reflectiveCurveToRelative(1.03f, 0.39f, 1.41f, 0f)
                    lineTo(19.42f, 5.99f)
                    close()
                    moveTo(7.05f, 18.36f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                    lineToRelative(-1.06f, 1.06f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                    reflectiveCurveToRelative(1.03f, 0.39f, 1.41f, 0f)
                    lineTo(7.05f, 18.36f)
                    close()
                }
            }.build()
            return _lightMode!!
        }

    private var _localPharmacy: ImageVector? = null
    val LocalPharmacy: ImageVector
        get() {
            if (_localPharmacy != null) return _localPharmacy!!
            _localPharmacy = ImageVector.Builder(
                name = "Rounded.LocalPharmacy",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(18.89f, 5f)
                    horizontalLineToRelative(-0.53f)
                    lineToRelative(0.71f, -1.97f)
                    curveToRelative(0.24f, -0.65f, -0.1f, -1.37f, -0.75f, -1.6f)
                    curveToRelative(-0.65f, -0.24f, -1.37f, 0.1f, -1.61f, 0.75f)
                    lineTo(15.69f, 5f)
                    horizontalLineTo(5.1f)
                    curveTo(3.73f, 5f, 2.77f, 6.34f, 3.2f, 7.63f)
                    lineTo(5f, 13f)
                    lineToRelative(-1.79f, 5.37f)
                    curveTo(2.77f, 19.66f, 3.74f, 21f, 5.1f, 21f)
                    horizontalLineToRelative(13.78f)
                    curveToRelative(1.36f, 0f, 2.33f, -1.34f, 1.9f, -2.63f)
                    lineTo(19f, 13f)
                    lineToRelative(1.78f, -5.37f)
                    curveTo(21.21f, 6.34f, 20.25f, 5f, 18.89f, 5f)
                    close()
                    moveTo(15f, 14f)
                    horizontalLineToRelative(-2f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(-2f)
                    horizontalLineTo(9f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(-2f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(2f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    close()
                }
            }.build()
            return _localPharmacy!!
        }

    private var _payments: ImageVector? = null
    val Payments: ImageVector
        get() {
            if (_payments != null) return _payments!!
            _payments = ImageVector.Builder(
                name = "Rounded.Payments",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(23f, 8f)
                    verticalLineToRelative(10f)
                    curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f)
                    horizontalLineTo(5f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    horizontalLineToRelative(16f)
                    verticalLineTo(8f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveTo(23f, 7.45f, 23f, 8f)
                    close()
                    moveTo(4f, 16f)
                    curveToRelative(-1.66f, 0f, -3f, -1.34f, -3f, -3f)
                    verticalLineTo(7f)
                    curveToRelative(0f, -1.66f, 1.34f, -3f, 3f, -3f)
                    horizontalLineToRelative(12f)
                    curveToRelative(1.66f, 0f, 3f, 1.34f, 3f, 3f)
                    verticalLineToRelative(7f)
                    curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f)
                    horizontalLineTo(4f)
                    close()
                    moveTo(7f, 10f)
                    curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
                    reflectiveCurveToRelative(3f, -1.34f, 3f, -3f)
                    reflectiveCurveToRelative(-1.34f, -3f, -3f, -3f)
                    reflectiveCurveTo(7f, 8.34f, 7f, 10f)
                    close()
                }
            }.build()
            return _payments!!
        }

    private var _photoCamera: ImageVector? = null
    val PhotoCamera: ImageVector
        get() {
            if (_photoCamera != null) return _photoCamera!!
            _photoCamera = ImageVector.Builder(
                name = "Rounded.PhotoCamera",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(12f, 12f)
                    moveToRelative(-3f, 0f)
                    arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
                    arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
                }
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(20f, 4f)
                    horizontalLineToRelative(-3.17f)
                    lineToRelative(-1.24f, -1.35f)
                    curveToRelative(-0.37f, -0.41f, -0.91f, -0.65f, -1.47f, -0.65f)
                    lineTo(9.88f, 2f)
                    curveToRelative(-0.56f, 0f, -1.1f, 0.24f, -1.48f, 0.65f)
                    lineTo(7.17f, 4f)
                    lineTo(4f, 4f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(12f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(16f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(22f, 6f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(12f, 17f)
                    curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
                    reflectiveCurveToRelative(2.24f, -5f, 5f, -5f)
                    reflectiveCurveToRelative(5f, 2.24f, 5f, 5f)
                    reflectiveCurveToRelative(-2.24f, 5f, -5f, 5f)
                    close()
                }
            }.build()
            return _photoCamera!!
        }

    private var _restaurant: ImageVector? = null
    val Restaurant: ImageVector
        get() {
            if (_restaurant != null) return _restaurant!!
            _restaurant = ImageVector.Builder(
                name = "Rounded.Restaurant",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(16f, 6f)
                    verticalLineToRelative(6f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(1f)
                    verticalLineToRelative(7f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    lineTo(21f, 3.13f)
                    curveToRelative(0f, -0.65f, -0.61f, -1.13f, -1.24f, -0.98f)
                    curveTo(17.6f, 2.68f, 16f, 4.51f, 16f, 6f)
                    close()
                    moveTo(11f, 9f)
                    lineTo(9f, 9f)
                    lineTo(9f, 3f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(6f)
                    lineTo(5f, 9f)
                    lineTo(5f, 3f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(6f)
                    curveToRelative(0f, 2.21f, 1.79f, 4f, 4f, 4f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-8f)
                    curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f)
                    lineTo(13f, 3f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(6f)
                    close()
                }
            }.build()
            return _restaurant!!
        }

    private var _schedule: ImageVector? = null
    val Schedule: ImageVector
        get() {
            if (_schedule != null) return _schedule!!
            _schedule = ImageVector.Builder(
                name = "Rounded.Schedule",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(11.99f, 2f)
                    curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
                    curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                    reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                    close()
                    moveTo(12f, 20f)
                    curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f)
                    reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
                    reflectiveCurveToRelative(8f, 3.58f, 8f, 8f)
                    reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f)
                    close()
                    moveTo(11.78f, 7f)
                    horizontalLineToRelative(-0.06f)
                    curveToRelative(-0.4f, 0f, -0.72f, 0.32f, -0.72f, 0.72f)
                    verticalLineToRelative(4.72f)
                    curveToRelative(0f, 0.35f, 0.18f, 0.68f, 0.49f, 0.86f)
                    lineToRelative(4.15f, 2.49f)
                    curveToRelative(0.34f, 0.2f, 0.78f, 0.1f, 0.98f, -0.24f)
                    curveToRelative(0.21f, -0.34f, 0.1f, -0.79f, -0.25f, -0.99f)
                    lineToRelative(-3.87f, -2.3f)
                    lineTo(12.5f, 7.72f)
                    curveToRelative(0f, -0.4f, -0.32f, -0.72f, -0.72f, -0.72f)
                    close()
                }
            }.build()
            return _schedule!!
        }

    private var _sortByAlpha: ImageVector? = null
    val SortByAlpha: ImageVector
        get() {
            if (_sortByAlpha != null) return _sortByAlpha!!
            _sortByAlpha = ImageVector.Builder(
                name = "Rounded.SortByAlpha",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(12.93f, 2.65f)
                    curveToRelative(-0.2f, -0.2f, -0.51f, -0.2f, -0.71f, 0f)
                    lineToRelative(-2.01f, 2.01f)
                    horizontalLineToRelative(4.72f)
                    lineToRelative(-2f, -2.01f)
                    close()
                    moveTo(12.23f, 21.35f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                    lineToRelative(1.98f, -1.98f)
                    horizontalLineToRelative(-4.66f)
                    lineToRelative(1.97f, 1.98f)
                    close()
                    moveTo(10.98f, 17.73f)
                    curveToRelative(0.6f, 0f, 1.01f, -0.6f, 0.79f, -1.16f)
                    lineTo(8.04f, 7.03f)
                    curveToRelative(-0.18f, -0.46f, -0.63f, -0.76f, -1.12f, -0.76f)
                    curveToRelative(-0.49f, 0f, -0.94f, 0.3f, -1.12f, 0.76f)
                    lineToRelative(-3.74f, 9.53f)
                    curveToRelative(-0.22f, 0.56f, 0.19f, 1.16f, 0.79f, 1.16f)
                    curveToRelative(0.35f, 0f, 0.67f, -0.22f, 0.8f, -0.55f)
                    lineToRelative(0.71f, -1.9f)
                    horizontalLineToRelative(5.11f)
                    lineToRelative(0.71f, 1.9f)
                    curveToRelative(0.13f, 0.34f, 0.45f, 0.56f, 0.8f, 0.56f)
                    close()
                    moveTo(4.97f, 13.64f)
                    lineToRelative(1.94f, -5.18f)
                    lineToRelative(1.94f, 5.18f)
                    lineTo(4.97f, 13.64f)
                    close()
                    moveTo(21.05f, 16.14f)
                    horizontalLineToRelative(-5.33f)
                    lineToRelative(5.72f, -8.29f)
                    curveToRelative(0.46f, -0.66f, -0.02f, -1.57f, -0.82f, -1.57f)
                    horizontalLineToRelative(-6.48f)
                    curveToRelative(-0.44f, 0f, -0.79f, 0.36f, -0.79f, 0.8f)
                    verticalLineToRelative(0.01f)
                    curveToRelative(0f, 0.44f, 0.36f, 0.8f, 0.79f, 0.8f)
                    horizontalLineToRelative(5.09f)
                    lineToRelative(-5.73f, 8.28f)
                    curveToRelative(-0.46f, 0.66f, 0.02f, 1.57f, 0.82f, 1.57f)
                    horizontalLineToRelative(6.72f)
                    curveToRelative(0.44f, 0f, 0.79f, -0.36f, 0.79f, -0.79f)
                    curveToRelative(0.02f, -0.45f, -0.34f, -0.81f, -0.78f, -0.81f)
                    close()
                }
            }.build()
            return _sortByAlpha!!
        }

    private var _storefront: ImageVector? = null
    val Storefront: ImageVector
        get() {
            if (_storefront != null) return _storefront!!
            _storefront = ImageVector.Builder(
                name = "Rounded.Storefront",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(21.9f, 7.89f)
                    lineToRelative(-1.05f, -3.37f)
                    curveToRelative(-0.22f, -0.9f, -1f, -1.52f, -1.91f, -1.52f)
                    horizontalLineTo(5.05f)
                    curveToRelative(-0.9f, 0f, -1.69f, 0.63f, -1.9f, 1.52f)
                    lineTo(2.1f, 7.89f)
                    curveTo(1.64f, 9.86f, 2.95f, 11f, 3f, 11.06f)
                    verticalLineTo(19f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineToRelative(-7.94f)
                    curveTo(22.12f, 9.94f, 22.09f, 8.65f, 21.9f, 7.89f)
                    close()
                    moveTo(13f, 5f)
                    horizontalLineToRelative(1.96f)
                    lineToRelative(0.54f, 3.52f)
                    curveTo(15.59f, 9.23f, 15.11f, 10f, 14.22f, 10f)
                    curveTo(13.55f, 10f, 13f, 9.41f, 13f, 8.69f)
                    verticalLineTo(5f)
                    close()
                    moveTo(6.44f, 8.86f)
                    curveTo(6.36f, 9.51f, 5.84f, 10f, 5.23f, 10f)
                    curveTo(4.3f, 10f, 3.88f, 9.03f, 4.04f, 8.36f)
                    lineTo(5.05f, 5f)
                    horizontalLineToRelative(1.97f)
                    lineTo(6.44f, 8.86f)
                    close()
                    moveTo(11f, 8.69f)
                    curveTo(11f, 9.41f, 10.45f, 10f, 9.71f, 10f)
                    curveToRelative(-0.75f, 0f, -1.3f, -0.7f, -1.22f, -1.48f)
                    lineTo(9.04f, 5f)
                    horizontalLineTo(11f)
                    verticalLineTo(8.69f)
                    close()
                    moveTo(18.77f, 10f)
                    curveToRelative(-0.61f, 0f, -1.14f, -0.49f, -1.21f, -1.14f)
                    lineTo(16.98f, 5f)
                    lineToRelative(1.93f, -0.01f)
                    lineToRelative(1.05f, 3.37f)
                    curveTo(20.12f, 9.03f, 19.71f, 10f, 18.77f, 10f)
                    close()
                }
            }.build()
            return _storefront!!
        }

    private var _sync: ImageVector? = null
    val Sync: ImageVector
        get() {
            if (_sync != null) return _sync!!
            _sync = ImageVector.Builder(
                name = "Rounded.Sync",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(12f, 4f)
                    lineTo(12f, 2.21f)
                    curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    lineToRelative(-2.8f, 2.79f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                    lineToRelative(2.79f, 2.79f)
                    curveToRelative(0.32f, 0.31f, 0.86f, 0.09f, 0.86f, -0.36f)
                    lineTo(12f, 6f)
                    curveToRelative(3.31f, 0f, 6f, 2.69f, 6f, 6f)
                    curveToRelative(0f, 0.79f, -0.15f, 1.56f, -0.44f, 2.25f)
                    curveToRelative(-0.15f, 0.36f, -0.04f, 0.77f, 0.23f, 1.04f)
                    curveToRelative(0.51f, 0.51f, 1.37f, 0.33f, 1.64f, -0.34f)
                    curveToRelative(0.37f, -0.91f, 0.57f, -1.91f, 0.57f, -2.95f)
                    curveToRelative(0f, -4.42f, -3.58f, -8f, -8f, -8f)
                    close()
                    moveTo(12f, 18f)
                    curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
                    curveToRelative(0f, -0.79f, 0.15f, -1.56f, 0.44f, -2.25f)
                    curveToRelative(0.15f, -0.36f, 0.04f, -0.77f, -0.23f, -1.04f)
                    curveToRelative(-0.51f, -0.51f, -1.37f, -0.33f, -1.64f, 0.34f)
                    curveTo(4.2f, 9.96f, 4f, 10.96f, 4f, 12f)
                    curveToRelative(0f, 4.42f, 3.58f, 8f, 8f, 8f)
                    verticalLineToRelative(1.79f)
                    curveToRelative(0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                    lineToRelative(2.79f, -2.79f)
                    curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0f, -0.71f)
                    lineToRelative(-2.79f, -2.79f)
                    curveToRelative(-0.31f, -0.31f, -0.85f, -0.09f, -0.85f, 0.36f)
                    lineTo(12f, 18f)
                    close()
                }
            }.build()
            return _sync!!
        }

    private var _trendingUp: ImageVector? = null
    val TrendingUp: ImageVector
        get() {
            if (_trendingUp != null) return _trendingUp!!
            _trendingUp = ImageVector.Builder(
                name = "Rounded.TrendingUp",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(16.85f, 6.85f)
                    lineToRelative(1.44f, 1.44f)
                    lineToRelative(-4.88f, 4.88f)
                    lineToRelative(-3.29f, -3.29f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-6f, 6.01f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(9.41f, 12f)
                    lineToRelative(3.29f, 3.29f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(5.59f, -5.58f)
                    lineToRelative(1.44f, 1.44f)
                    curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.35f)
                    verticalLineTo(6.5f)
                    curveToRelative(0.01f, -0.28f, -0.21f, -0.5f, -0.49f, -0.5f)
                    horizontalLineToRelative(-4.29f)
                    curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.36f, 0.85f)
                    close()
                }
            }.build()
            return _trendingUp!!
        }

    private var _viewList: ImageVector? = null
    val ViewList: ImageVector
        get() {
            if (_viewList != null) return _viewList!!
            _viewList = ImageVector.Builder(
                name = "Rounded.ViewList",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(4f, 14f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(2f)
                    curveTo(3f, 13.55f, 3.45f, 14f, 4f, 14f)
                    close()
                    moveTo(4f, 19f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(2f)
                    curveTo(3f, 18.55f, 3.45f, 19f, 4f, 19f)
                    close()
                    moveTo(4f, 9f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineTo(6f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(4f)
                    curveTo(3.45f, 5f, 3f, 5.45f, 3f, 6f)
                    verticalLineToRelative(2f)
                    curveTo(3f, 8.55f, 3.45f, 9f, 4f, 9f)
                    close()
                    moveTo(9f, 14f)
                    horizontalLineToRelative(11f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(9f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(2f)
                    curveTo(8f, 13.55f, 8.45f, 14f, 9f, 14f)
                    close()
                    moveTo(9f, 19f)
                    horizontalLineToRelative(11f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(9f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(2f)
                    curveTo(8f, 18.55f, 8.45f, 19f, 9f, 19f)
                    close()
                    moveTo(8f, 6f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(11f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineTo(6f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(9f)
                    curveTo(8.45f, 5f, 8f, 5.45f, 8f, 6f)
                    close()
                }
            }.build()
            return _viewList!!
        }
}
