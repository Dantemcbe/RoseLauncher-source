package com.dantekt.roselauncher.game.module.visual

import android.annotation.SuppressLint
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.dantekt.roselauncher.game.InterceptablePacket
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.game.ModuleCategory
import com.dantekt.roselauncher.render.RenderOverlayView
import org.cloudburstmc.math.matrix.Matrix4f
import org.cloudburstmc.math.vector.Vector2f
import org.cloudburstmc.math.vector.Vector3f
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin










class BlockESPModule : Module("block_esp", ModuleCategory.Visual) {

    companion object {
        private var renderView: RenderOverlayView? = null

        fun setRenderView(view: RenderOverlayView) {
            renderView = view
        }

        private data class Target(
            val label: String,
            val color: Int,
            val ids: List<String>
        )

        private fun mc(vararg names: String) = names.map { "minecraft:$it" }

        private val ALL_TARGETS = listOf(
            Target("Diamond", Color.rgb(0, 255, 255), mc("diamond_ore", "deepslate_diamond_ore")),
            Target("Emerald", Color.rgb(0, 255, 0), mc("emerald_ore", "deepslate_emerald_ore")),
            Target("Gold", Color.rgb(255, 215, 0), mc("gold_ore", "deepslate_gold_ore", "nether_gold_ore")),
            Target("Iron", Color.rgb(255, 200, 160), mc("iron_ore", "deepslate_iron_ore")),
            Target("Coal", Color.rgb(130, 130, 130), mc("coal_ore", "deepslate_coal_ore")),
            Target("Lapis", Color.rgb(60, 90, 255), mc("lapis_ore", "deepslate_lapis_ore")),
            Target(
                "Redstone", Color.rgb(255, 40, 40),
                mc("redstone_ore", "lit_redstone_ore", "deepslate_redstone_ore", "lit_deepslate_redstone_ore")
            ),
            Target("Copper", Color.rgb(255, 130, 50), mc("copper_ore", "deepslate_copper_ore")),
            Target("Debris", Color.rgb(140, 70, 50), mc("ancient_debris")),
            Target("Quartz", Color.rgb(255, 220, 220), mc("nether_quartz_ore")),
            Target(
                "Storage", Color.rgb(255, 150, 0),
                mc("chest", "trapped_chest", "ender_chest", "barrel")
            ),
            Target("Spawner", Color.rgb(180, 0, 255), mc("mob_spawner"))
        )
    }

    private data class Hit(val x: Int, val y: Int, val z: Int, val color: Int, val label: String)


    private val diamond by boolValue("diamond", true)
    private val emerald by boolValue("emerald", true)
    private val gold by boolValue("gold", true)
    private val iron by boolValue("iron", false)
    private val coal by boolValue("coal", false)
    private val lapis by boolValue("lapis", true)
    private val redstone by boolValue("redstone", true)
    private val copper by boolValue("copper", false)
    private val debris by boolValue("debris", true)
    private val quartz by boolValue("quartz", true)
    private val storage by boolValue("storage", true)
    private val spawner by boolValue("spawner", true)


    private val radius by intValue("radius", 24, 8..48)
    private val maxResults by intValue("max_results", 128, 16..256)
    private val scanIntervalMs by intValue("scan_interval_ms", 750, 250..5000)


    private val fov by floatValue("fov", 110f, 40f..110f)
    private val strokeWidth by floatValue("stroke_width", 2f, 1f..10f)
    private val showDistance by boolValue("show_distance", true)
    private val showNames by boolValue("show_names", true)
    private val tracers by boolValue("tracers", false)

    @Volatile
    private var snapshot: List<Hit> = emptyList()

    @Volatile
    private var scanThread: Thread? = null

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {

    }

    override fun onEnabled() {
        super.onEnabled()
        startScanThread()
        renderView?.invalidate()
    }

    override fun onDisabled() {
        super.onDisabled()
        stopScanThread()
        snapshot = emptyList()
        renderView?.invalidate()
    }

    override fun onDisconnect(reason: String) {
        snapshot = emptyList()
    }

    private fun startScanThread() {
        if (scanThread?.isAlive == true) return
        val t = Thread({
            while (isEnabled) {
                try {
                    if (isSessionCreated) scanOnce()
                } catch (_: Exception) {
                }
                try {
                    Thread.sleep(scanIntervalMs.toLong())
                } catch (_: InterruptedException) {
                    break
                }
            }
        }, "RoseBlockESPScan").apply { isDaemon = true }
        scanThread = t
        t.start()
    }

    private fun stopScanThread() {
        scanThread?.interrupt()
        scanThread = null
    }

    private fun activeTargets(): Map<String, Target> {
        val flags = listOf(
            diamond to ALL_TARGETS[0],
            emerald to ALL_TARGETS[1],
            gold to ALL_TARGETS[2],
            iron to ALL_TARGETS[3],
            coal to ALL_TARGETS[4],
            lapis to ALL_TARGETS[5],
            redstone to ALL_TARGETS[6],
            copper to ALL_TARGETS[7],
            debris to ALL_TARGETS[8],
            quartz to ALL_TARGETS[9],
            storage to ALL_TARGETS[10],
            spawner to ALL_TARGETS[11]
        )
        val out = HashMap<String, Target>()
        for ((enabled, target) in flags) {
            if (enabled) for (id in target.ids) out[id] = target
        }
        return out
    }

    private fun scanOnce() {
        val active = activeTargets()
        if (active.isEmpty()) {
            snapshot = emptyList()
            return
        }
        val chunks = session.level.chunks
        if (chunks.size == 0) {
            snapshot = emptyList()
            return
        }
        val p = session.localPlayer
        val cx = floor(p.posX).toInt()
        val cy = floor(p.posY).toInt()
        val cz = floor(p.posZ).toInt()
        val r = radius
        val found = ArrayList<Hit>(256)
        for (x in cx - r..cx + r) {
            for (z in cz - r..cz + r) {
                for (y in cy - r..cy + r) {
                    val name = chunks.getBlockName(x, y, z) ?: continue
                    val t = active[name] ?: continue
                    found.add(Hit(x, y, z, t.color, t.label))
                }
            }
        }
        if (found.isEmpty()) {
            snapshot = emptyList()
            return
        }
        val max = maxResults
        found.sortBy {
            val dx = (it.x - cx).toDouble()
            val dy = (it.y - cy).toDouble()
            val dz = (it.z - cz).toDouble()
            dx * dx + dy * dy + dz * dz
        }
        snapshot = if (found.size > max) found.subList(0, max) else found
    }



    private fun rotateX(angle: Float): Matrix4f {
        val rad = Math.toRadians(angle.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Matrix4f.from(
            1f, 0f, 0f, 0f,
            0f, c, -s, 0f,
            0f, s, c, 0f,
            0f, 0f, 0f, 1f
        )
    }

    private fun rotateY(angle: Float): Matrix4f {
        val rad = Math.toRadians(angle.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Matrix4f.from(
            c, 0f, s, 0f,
            0f, 1f, 0f, 0f,
            -s, 0f, c, 0f,
            0f, 0f, 0f, 1f
        )
    }

    private fun worldToScreen(pos: Vector3f, viewProjMatrix: Matrix4f, screenWidth: Int, screenHeight: Int): Vector2f? {
        val w = viewProjMatrix.get(3, 0) * pos.x +
            viewProjMatrix.get(3, 1) * pos.y +
            viewProjMatrix.get(3, 2) * pos.z +
            viewProjMatrix.get(3, 3)
        if (w < 0.01f) return null
        val inverseW = 1f / w
        val screenX = screenWidth / 2f + (0.5f * ((viewProjMatrix.get(0, 0) * pos.x +
            viewProjMatrix.get(0, 1) * pos.y +
            viewProjMatrix.get(0, 2) * pos.z +
            viewProjMatrix.get(0, 3)) * inverseW) * screenWidth + 0.5f)
        val screenY = screenHeight / 2f - (0.5f * ((viewProjMatrix.get(1, 0) * pos.x +
            viewProjMatrix.get(1, 1) * pos.y +
            viewProjMatrix.get(1, 2) * pos.z +
            viewProjMatrix.get(1, 3)) * inverseW) * screenHeight + 0.5f)
        return Vector2f.from(screenX, screenY)
    }

    fun render(canvas: Canvas) {
        if (!isEnabled || !isSessionCreated) return
        val hits = snapshot
        if (hits.isEmpty()) return

        val player = session.localPlayer
        val screenWidth = canvas.width
        val screenHeight = canvas.height
        val viewProjMatrix = Matrix4f.createPerspective(
            fov, screenWidth.toFloat() / screenHeight, 0.1f, 256f
        )
            .mul(
                Matrix4f.createTranslation(player.vec3Position)
                    .mul(rotateY(-player.rotationYaw - 180))
                    .mul(rotateX(-player.rotationPitch))
                    .invert()
            )

        val maxDist = radius + 4f
        val boxPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = this@BlockESPModule.strokeWidth
            isAntiAlias = true
        }

        for (hit in hits) {
            val dx = hit.x + 0.5f - player.posX
            val dy = hit.y + 0.5f - player.posY
            val dz = hit.z + 0.5f - player.posZ
            val dist = kotlin.math.sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
            if (dist > maxDist) continue

            var minX = Double.MAX_VALUE
            var minY = Double.MAX_VALUE
            var maxX = -Double.MAX_VALUE
            var maxY = -Double.MAX_VALUE
            var projected = 0
            for (cx in 0..1) for (cy in 0..1) for (cz in 0..1) {
                val sp = worldToScreen(
                    Vector3f.from((hit.x + cx).toFloat(), (hit.y + cy).toFloat(), (hit.z + cz).toFloat()),
                    viewProjMatrix, screenWidth, screenHeight
                ) ?: continue
                projected++
                if (sp.x < minX) minX = sp.x.toDouble()
                if (sp.y < minY) minY = sp.y.toDouble()
                if (sp.x > maxX) maxX = sp.x.toDouble()
                if (sp.y > maxY) maxY = sp.y.toDouble()
            }
            if (projected < 4) continue
            if (minX >= screenWidth || minY >= screenHeight || maxX <= 0 || maxY <= 0) continue

            boxPaint.color = hit.color
            val pad = boxPaint.strokeWidth / 2
            canvas.drawRect(
                minX.toFloat() + pad, minY.toFloat() + pad,
                maxX.toFloat() - pad, maxY.toFloat() - pad, boxPaint
            )

            if (tracers) {
                canvas.drawLine(
                    screenWidth / 2f, screenHeight.toFloat(),
                    ((minX + maxX) / 2).toFloat(), ((minY + maxY) / 2).toFloat(), boxPaint
                )
            }

            if (showNames || showDistance) {
                drawLabel(canvas, boxPaint.color, minX, minY, maxX, hit, dist)
            }
        }
    }

    @SuppressLint("DefaultLocale")
    private fun drawLabel(
        canvas: Canvas, color: Int, minX: Double, minY: Double, maxX: Double, hit: Hit, dist: Float
    ) {
        val info = buildString {
            if (showNames) append(hit.label)
            if (showDistance) {
                if (isNotEmpty()) append(" | ")
                append(String.format("%.1f", dist) + "m")
            }
        }
        if (info.isEmpty()) return

        val bgPaint = Paint().apply {
            this.color = Color.argb(160, 0, 0, 0)
            style = Paint.Style.FILL
        }
        val outlinePaint = Paint().apply {
            this.color = Color.BLACK
            textSize = 28f
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val textPaint = Paint().apply {
            this.color = color
            textSize = 28f
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val textX = ((minX + maxX) / 2).toFloat()
        val textY = minY.toFloat() - 8
        val bounds = android.graphics.Rect()
        textPaint.getTextBounds(info, 0, info.length, bounds)
        val pad = 8f
        canvas.drawRoundRect(
            android.graphics.RectF(
                textX - bounds.width() / 2 - pad,
                textY - bounds.height() - pad,
                textX + bounds.width() / 2 + pad,
                textY + pad
            ), 4f, 4f, bgPaint
        )
        canvas.drawText(info, textX, textY, outlinePaint)
        canvas.drawText(info, textX, textY, textPaint)
    }
}
