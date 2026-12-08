package com.dantekt.roselauncher.game.module.combat

import com.dantekt.roselauncher.game.InterceptablePacket
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.game.ModuleCategory
import com.dantekt.roselauncher.game.entity.Entity
import com.dantekt.roselauncher.game.entity.Player
import com.dantekt.roserelay.logger.PacketLogger
import org.cloudburstmc.math.vector.Vector2f
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.entity.EntityEventType
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.InventoryTransactionType
import org.cloudburstmc.protocol.bedrock.packet.AnimatePacket
import org.cloudburstmc.protocol.bedrock.packet.EntityEventPacket
import org.cloudburstmc.protocol.bedrock.packet.InteractPacket
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt






















class KillAuraModule : Module("kill_aura", ModuleCategory.Combat) {

    enum class TargetMode {
        NEAREST,
        MULTI
    }

    enum class SwingMode {
        BOTH,
        CLIENT,
        SERVER,
        NONE
    }

    enum class RotationMode {

        FAST,

        SLOW,

        SMOOTH
    }

    private var targetMode by enumValue("target", TargetMode.NEAREST, TargetMode::class.java)
    private var cps by intValue("cps", 10, 1..20)
    private var range by floatValue("range", 4.2f, 2f..8f)
    private var swingMode by enumValue("swing", SwingMode.BOTH, SwingMode::class.java)
    private var rotationMode by enumValue("rotation", RotationMode.SMOOTH, RotationMode::class.java)






    private var rotationSpeed by floatValue("rotation_speed", 1.5f, 0.5f..3.0f)






    private var hurtCooldown by intValue("hurt_cooldown", 550, 100..1000)

    private val lastHurtAt = mutableMapOf<Long, Long>()

    private var attackTokens = 0.0
    private var lastTickMs = 0L
    private var lastApplied: Vector2f? = null










    private val pendingHits = ArrayDeque<Long>()

    override fun onEnabled() {
        super.onEnabled()
        PacketLogger.event("killaura on target=$targetMode cps=$cps range=$range swing=$swingMode rotation=$rotationMode speed=$rotationSpeed")
    }

    override fun onDisabled() {
        super.onDisabled()
        reset()
    }

    override fun onDisconnect(reason: String) {
        reset()
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled || !isSessionCreated) return
        val packet = interceptablePacket.packet



        if (packet is EntityEventPacket && packet.type == EntityEventType.HURT) {
            lastHurtAt[packet.runtimeEntityId] = System.currentTimeMillis()
            PacketLogger.event("killaura hurt rid=${packet.runtimeEntityId}")
            return
        }

        val input = packet as? PlayerAuthInputPacket ?: return
        val origin = input.position?.takeIf { it.isFinite() }
            ?: session.localPlayer.vec3Position
        if (!origin.isFinite()) return

        val targets = collectTargets(origin)
        if (targets.isEmpty()) return
        val primary = targets.first()





        val eye = Vector3f.from(origin.x, origin.y + EYE_HEIGHT, origin.z)
        val desired = rotationTo(eye, primary.aimPoint()) ?: return
        val current = currentRotation(input)



        val now = System.currentTimeMillis()
        if (lastTickMs == 0L) lastTickMs = now
        val elapsed = (now - lastTickMs).coerceAtLeast(0L)
        lastTickMs = now
        attackTokens = (attackTokens + elapsed * cps / 1000.0)
            .coerceAtMost(cps.coerceAtLeast(1).toDouble())





        val rangeSq = range * range
        val due = ArrayList(pendingHits)
        pendingHits.clear()
        for (runtimeId in due) {
            if (attackTokens < 1.0) break
            val victim = session.level.entityMap[runtimeId]
                ?.takeIf { it.isValidTarget(origin, rangeSq, now) }
                ?: continue
            attackTokens -= 1.0
            runCatching { attack(victim) }
        }





        var applied = current
        val currentHit = rayHitDistance(eye, cameraOrientation(current), primary)
        if (currentHit == null || currentHit > MAX_ATTACK_REACH) {
            applied = stepRotation(current, desired)



            val last = lastApplied
            if (last != null && applied.x == last.x && applied.y == last.y) {
                applied = Vector2f.from(applied.x, normalizeYaw(applied.y + DUPLICATE_EPSILON))
            }
        }
        lastApplied = applied
        if (applied !== current) {
            applyRotation(input, applied)
            interceptablePacket.markModified()
        }
        session.localPlayer.rotate(applied.y, applied.x, applied.y)






        val lookDir = cameraOrientation(applied)
        val selected = when (targetMode) {
            TargetMode.NEAREST -> listOf(primary)
            TargetMode.MULTI -> targets
        }
        for (target in selected) {
            val hitDist = rayHitDistance(eye, lookDir, target) ?: continue
            if (hitDist > MAX_ATTACK_REACH) continue
            if (!pendingHits.contains(target.runtimeEntityId)) {
                pendingHits.add(target.runtimeEntityId)
            }
        }
    }

    private fun collectTargets(origin: Vector3f): List<Entity> {
        val rangeSq = range * range
        val now = System.currentTimeMillis()
        return session.level.entityMap.values
            .asSequence()
            .filter { it.isValidTarget(origin, rangeSq, now) }
            .sortedBy { it.distanceSq(origin) }
            .toList()
    }

    private fun Entity.isValidTarget(origin: Vector3f, rangeSq: Float, now: Long): Boolean {
        if (this !is Player) return false
        if (runtimeEntityId == 0L) return false
        val local = session.localPlayer
        if (runtimeEntityId == local.runtimeEntityId) return false
        if (uniqueEntityId == local.uniqueEntityId) return false
        if (uuid == local.uuid) return false
        if (username.isBlank()) return false
        if (!vec3Position.isFinite()) return false
        if (distanceSq(origin) > rangeSq) return false

        if (now - (lastHurtAt[runtimeEntityId] ?: 0L) < hurtCooldown) return false


        val health = attributes[ATTRIBUTE_HEALTH]?.value
            ?: attributes[ATTRIBUTE_HEALTH_SHORT]?.value
        if (health != null && health <= 0f) return false
        return true
    }

    private fun attack(target: Entity) {
        val local = session.localPlayer
        val playerPos = local.vec3Position
        val targetPos = target.vec3Position

        val dx = targetPos.x - playerPos.x
        val dy = targetPos.y - playerPos.y
        val dz = targetPos.z - playerPos.z
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        PacketLogger.event(
            "killaura hit rid=${target.runtimeEntityId} dist=${"%.2f".format(dist)} " +
                "hand=${local.inventory.hand.definition.identifier} slot=${local.inventory.heldItemSlot}"
        )


        session.serverBound(InteractPacket().apply {
            action = InteractPacket.Action.MOUSEOVER
            runtimeEntityId = target.runtimeEntityId
            mousePosition = targetPos
        })




        session.serverBound(InventoryTransactionPacket().apply {
            transactionType = InventoryTransactionType.ITEM_USE_ON_ENTITY
            actionType = ATTACK_ACTION_TYPE
            runtimeEntityId = target.runtimeEntityId
            hotbarSlot = local.inventory.heldItemSlot
            itemInHand = local.inventory.hand.toBuilder()
                .usingNetId(false)
                .netId(0)
                .build()
            playerPosition = playerPos
            clickPosition = targetPos
        })


        when (swingMode) {
            SwingMode.BOTH -> {
                session.serverBound(buildSwing())
                session.clientBound(buildSwing())
            }
            SwingMode.SERVER -> session.serverBound(buildSwing())
            SwingMode.CLIENT -> session.clientBound(buildSwing())
            SwingMode.NONE -> {}
        }
    }

    private fun buildSwing() = AnimatePacket().apply {
        action = AnimatePacket.Action.SWING_ARM
        runtimeEntityId = session.localPlayer.runtimeEntityId
        swingSource = AnimatePacket.SwingSource.ATTACK
    }





    private fun Entity.aimPoint(): Vector3f {
        return Vector3f.from(posX, posY + AIM_HEIGHT_OFFSET, posZ)
    }

    private fun currentRotation(input: PlayerAuthInputPacket): Vector2f {
        val rotation = input.rotation
        if (rotation != null && rotation.isFinite()) {
            return Vector2f.from(rotation.x.coerceIn(-90f, 90f), normalizeYaw(rotation.y))
        }
        val local = session.localPlayer
        return Vector2f.from(
            local.rotationPitch.coerceIn(-90f, 90f),
            normalizeYaw(local.rotationYaw)
        )
    }

    private fun stepRotation(current: Vector2f, desired: Vector2f): Vector2f {
        val speed = rotationSpeed.coerceIn(0.5f, 3.0f)
        return when (rotationMode) {
            RotationMode.FAST -> desired
            RotationMode.SLOW -> Vector2f.from(
                approach(current.x, desired.x, SLOW_PITCH_STEP * speed).coerceIn(-90f, 90f),
                normalizeYaw(current.y + clampDelta(angleDelta(current.y, desired.y), SLOW_YAW_STEP * speed))
            )
            RotationMode.SMOOTH -> {
                val yawDelta = angleDelta(current.y, desired.y)
                val pitchDelta = desired.x - current.x






                val factor = (SMOOTH_FACTOR * speed).coerceIn(0.05f, 0.95f)
                val snap = SMOOTH_SNAP * speed
                val maxYaw = SMOOTH_MAX_YAW_STEP * speed
                val maxPitch = SMOOTH_MAX_PITCH_STEP * speed
                val yawStep = if (abs(yawDelta) < snap) {
                    yawDelta
                } else {
                    clampDelta(yawDelta * factor, maxYaw)
                }
                val pitchStep = if (abs(pitchDelta) < snap) {
                    pitchDelta
                } else {
                    clampDelta(pitchDelta * factor, maxPitch)
                }
                Vector2f.from(
                    (current.x + pitchStep).coerceIn(-90f, 90f),
                    normalizeYaw(current.y + yawStep)
                )
            }
        }
    }

    private fun applyRotation(input: PlayerAuthInputPacket, rotation: Vector2f) {
        val clean = Vector2f.from(rotation.x.coerceIn(-90f, 90f), normalizeYaw(rotation.y))
        input.rotation = Vector3f.from(clean.x, clean.y, clean.y)
        input.interactRotation = clean
        input.cameraOrientation = cameraOrientation(clean)
    }













    private fun rayHitDistance(eye: Vector3f, dir: Vector3f, target: Entity): Float? {
        val half = PLAYER_HALF_WIDTH + HITBOX_EXPAND
        val (tx0, tx1) = slab(eye.x, dir.x, target.posX - half, target.posX + half) ?: return null
        val (ty0, ty1) = slab(eye.y, dir.y, target.posY - HITBOX_EXPAND, target.posY + PLAYER_HEIGHT + HITBOX_EXPAND) ?: return null
        val (tz0, tz1) = slab(eye.z, dir.z, target.posZ - half, target.posZ + half) ?: return null

        val enter = maxOf(tx0, ty0, tz0, 0f)
        val exit = minOf(tx1, ty1, tz1, MAX_ATTACK_REACH)
        return if (enter <= exit) enter else null
    }

    private fun slab(origin: Float, dir: Float, min: Float, max: Float): Pair<Float, Float>? {
        if (abs(dir) < 1e-8f) {

            return if (origin in min..max) {
                Pair(Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY)
            } else {
                null
            }
        }
        val t0 = (min - origin) / dir
        val t1 = (max - origin) / dir
        return if (t0 <= t1) Pair(t0, t1) else Pair(t1, t0)
    }

    private fun rotationTo(from: Vector3f, to: Vector3f): Vector2f? {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val dz = to.z - from.z
        val horizontalDistance = sqrt(dx * dx + dz * dz)
        val fullDistance = sqrt(dx * dx + dy * dy + dz * dz)
        if (!fullDistance.isFinite() || fullDistance < MIN_TARGET_DISTANCE) return null

        val yaw = normalizeYaw(Math.toDegrees(atan2(dz.toDouble(), dx.toDouble())).toFloat() - 90f)
        val pitch = Math.toDegrees(-atan2(dy.toDouble(), horizontalDistance.toDouble()))
            .toFloat()
            .coerceIn(-90f, 90f)
        if (!yaw.isFinite() || !pitch.isFinite()) return null

        return Vector2f.from(pitch, yaw)
    }

    private fun cameraOrientation(rotation: Vector2f): Vector3f {
        val pitchRad = Math.toRadians(rotation.x.toDouble())
        val yawRad = Math.toRadians(rotation.y.toDouble())
        val horizontal = cos(pitchRad)
        return Vector3f.from(
            (-sin(yawRad) * horizontal).toFloat(),
            (-sin(pitchRad)).toFloat(),
            (cos(yawRad) * horizontal).toFloat()
        )
    }

    private fun approach(current: Float, target: Float, maxStep: Float): Float {
        val delta = target - current
        return current + clampDelta(delta, maxStep)
    }

    private fun clampDelta(delta: Float, maxStep: Float): Float {
        return delta.coerceIn(-maxStep, maxStep)
    }

    private fun normalizeYaw(yaw: Float): Float {
        var normalized = yaw % 360f
        if (normalized <= -180f) normalized += 360f
        if (normalized > 180f) normalized -= 360f
        return normalized
    }

    private fun angleDelta(from: Float, to: Float): Float {
        return normalizeYaw(to - from)
    }

    private fun reset() {
        attackTokens = 0.0
        lastTickMs = 0L
        lastApplied = null
        pendingHits.clear()
        lastHurtAt.clear()
    }

    private fun Vector3f.isFinite(): Boolean {
        return x.isFinite() && y.isFinite() && z.isFinite()
    }

    private companion object {
        const val ATTACK_ACTION_TYPE = 1
        const val ATTRIBUTE_HEALTH = "minecraft:health"
        const val ATTRIBUTE_HEALTH_SHORT = "health"
        const val AIM_HEIGHT_OFFSET = 1.0f
        const val EYE_HEIGHT = 1.62f
        const val MIN_TARGET_DISTANCE = 0.1f



        const val MAX_ATTACK_REACH = 3.7f
        const val PLAYER_HALF_WIDTH = 0.3f
        const val PLAYER_HEIGHT = 1.8f

        const val HITBOX_EXPAND = 0.1f

        const val DUPLICATE_EPSILON = 0.03f
        const val SLOW_YAW_STEP = 16f
        const val SLOW_PITCH_STEP = 12f
        const val SMOOTH_FACTOR = 0.6f
        const val SMOOTH_SNAP = 1.0f
        const val SMOOTH_MAX_YAW_STEP = 18f
        const val SMOOTH_MAX_PITCH_STEP = 14f
    }
}
