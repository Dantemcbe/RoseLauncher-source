package com.dantekt.roselauncher.router.splash

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt






object SplashLayout {
    const val L_SCALE = 0.73f
    const val RDX = -179f
    const val RDY = -123f
    const val LDX = 471f
    const val LDY = 222f


    private const val R_LEFT = 183f
    private const val R_RIGHT = 882f
    private const val R_TOP = 270f
    private const val R_BOTTOM = 1026f
    private const val L_LEFT = 270f
    private const val L_RIGHT = 1071f
    private const val L_TOP = 252f
    private const val L_BOTTOM = 1089f

    private const val MARGIN = 40f

    data class Box(val left: Float, val top: Float, val w: Float, val h: Float)


    fun box(): Box {
        val lLeft = L_LEFT * L_SCALE + LDX
        val lRight = L_RIGHT * L_SCALE + LDX
        val lTop = L_TOP * L_SCALE + LDY
        val lBottom = L_BOTTOM * L_SCALE + LDY
        val rLeft = R_LEFT + RDX
        val rRight = R_RIGHT + RDX
        val rTop = R_TOP + RDY
        val rBottom = R_BOTTOM + RDY
        val left = minOf(rLeft, lLeft) - MARGIN
        val top = minOf(rTop, lTop) - MARGIN
        val right = maxOf(rRight, lRight) + MARGIN
        val bottom = maxOf(rBottom, lBottom) + MARGIN
        return Box(left, top, right - left, bottom - top)
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawJoinedMonogram(
    letterR: ImageBitmap,
    letterL: ImageBitmap,
    box: SplashLayout.Box,
    slideFraction: Float,
    alpha: Float
) {
    if (alpha <= 0f) return
    val k = minOf(size.width / box.w, size.height / box.h)
    val baseX = (size.width - box.w * k) / 2f - box.left * k
    val baseY = (size.height - box.h * k) / 2f - box.top * k

    val travel = size.width * 0.42f * slideFraction
    drawImage(
        image = letterR,
        dstOffset = IntOffset(
            (baseX + SplashLayout.RDX * k - travel).roundToInt(),
            (baseY + SplashLayout.RDY * k).roundToInt()
        ),
        dstSize = IntSize(
            (letterR.width * k).roundToInt(),
            (letterR.height * k).roundToInt()
        ),
        alpha = alpha,
        filterQuality = FilterQuality.High
    )
    drawImage(
        image = letterL,
        dstOffset = IntOffset(
            (baseX + SplashLayout.LDX * k + travel).roundToInt(),
            (baseY + SplashLayout.LDY * k).roundToInt()
        ),
        dstSize = IntSize(
            (letterL.width * SplashLayout.L_SCALE * k).roundToInt(),
            (letterL.height * SplashLayout.L_SCALE * k).roundToInt()
        ),
        alpha = alpha,
        filterQuality = FilterQuality.High
    )
}
