package com.dantekt.roselauncher.render

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.dantekt.roselauncher.game.ModuleManager
import com.dantekt.roselauncher.game.module.visual.BlockESPModule
import com.dantekt.roselauncher.game.module.visual.ESPModule

@SuppressLint("ClickableViewAccessibility")
class RenderOverlayView(context: Context) : View(context) {

    var editMode: Boolean = false
        private set

    private var hostWindowManager: WindowManager? = null
    private var hostParams: WindowManager.LayoutParams? = null

    var onRenderClick: ((MotionEvent) -> Unit)? = null

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            onRenderClick?.invoke(e)
            if (editMode && e.y > height - 150f && e.x < 150f) {
                quitEdit()
            }
            return true
        }
    })

    init {
        setOnTouchListener { _, event ->
            if (!editMode) return@setOnTouchListener false
            gestureDetector.onTouchEvent(event)
            true
        }
    }

    fun attach(windowManager: WindowManager?, params: WindowManager.LayoutParams?) {
        hostWindowManager = windowManager
        hostParams = params
    }

    fun refreshRender() {
        postInvalidate()
    }

    fun edit() {
        if (editMode) return
        val wm = hostWindowManager ?: return
        val params = hostParams ?: return
        params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        wm.updateViewLayout(this, params)
        editMode = true
        invalidate()
    }

    fun quitEdit() {
        if (!editMode) return
        val wm = hostWindowManager ?: run { editMode = false; return }
        val params = hostParams ?: run { editMode = false; return }
        params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        wm.updateViewLayout(this, params)
        editMode = false
        invalidate()
    }

    fun destroy() {
        try {
            hostWindowManager?.removeView(this)
        } catch (_: Exception) {
        }
        hostWindowManager = null
        hostParams = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        invalidate()
    }

    @SuppressLint("DrawAllocation")
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        ModuleManager.modules
            .filterIsInstance<ESPModule>()
            .filter { it.isEnabled && it.isSessionCreated }
            .forEach { it.render(canvas) }

        ModuleManager.modules
            .filterIsInstance<BlockESPModule>()
            .filter { it.isEnabled && it.isSessionCreated }
            .forEach { it.render(canvas) }

        if (ModuleManager.modules.any {
                (it is ESPModule || it is BlockESPModule) && it.isEnabled && it.isSessionCreated
            }) {
            postInvalidateOnAnimation()
        }

        if (editMode) {
            drawQuitEditButton(canvas)
        }
    }

    private fun drawQuitEditButton(canvas: Canvas) {
        val corners = floatArrayOf(0f, 0f, 25f, 25f, 0f, 0f, 0f, 0f)
        val rect = RectF(0f, height - 150f, 150f, height.toFloat())
        val path = Path()
        path.addRoundRect(rect, corners, Path.Direction.CW)
        canvas.drawPath(path, Paint().apply {
            color = Color.rgb(103, 80, 164)
            style = Paint.Style.FILL
            isAntiAlias = true
        })

        val arrowPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        val cx = 75f
        val cy = height - 75f
        val arrowPath = Path().apply {
            moveTo(cx + 25f, cy - 30f)
            lineTo(cx - 20f, cy)
            lineTo(cx + 25f, cy + 30f)
        }
        canvas.drawPath(arrowPath, arrowPaint)
    }
}
