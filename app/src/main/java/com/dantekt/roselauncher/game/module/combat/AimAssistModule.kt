package com.dantekt.roselauncher.game.module.combat

import com.dantekt.roselauncher.game.InterceptablePacket
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.game.ModuleCategory
import com.dantekt.roselauncher.game.entity.Entity
import com.dantekt.roselauncher.game.entity.Player
import com.dantekt.roserelay.logger.PacketLogger
import org.cloudburstmc.math.vector.Vector2f
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.ControlScheme
import org.cloudburstmc.protocol.bedrock.data.camera.CameraEase
import org.cloudburstmc.protocol.bedrock.data.camera.CameraSetInstruction
import org.cloudburstmc.protocol.bedrock.packet.CameraInstructionPacket
import org.cloudburstmc.protocol.bedrock.packet.ClientboundControlSchemeSetPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.common.NamedDefinition
import org.cloudburstmc.protocol.common.util.OptionalBoolean
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class AimAssistModule : Module("aim_assist", ModuleCategory.Combat) {

    private var range by floatValue("range", 24f, 2f..80f)

    private var sendingModifiedPacket = false
    private var lockedTargetId = NO_TARGET
    private var lastAimRotation: Vector2f? = null
    private var lastForcedCameraClearAt = 0L
    private var cameraPresetDefinition: NamedDefinition? = null
    private var cameraActive = false
    private var controlSchemeActive = false

    override fun onEnabled() {
        super.onEnabled()
        aimEvent("enabled")
    }

    override fun onDisabled() {
        super.onDisabled()
        aimEvent("disabled")
        resetState(forceClearCamera = true)
    }

    override fun onDisconnect(reason: String) {
        aimEvent("session disconnected: $reason")
        resetState(forceClearCamera = true)
    }

    private fun aimEvent(message: String) {
        PacketLogger.event("aim $message")
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled || !isSessionCreated || sendingModifiedPacket) return

        val packet = interceptablePacket.packet as? PlayerAuthInputPacket ?: return
        if (!handleAuthInput(packet)) return

        interceptablePacket.intercept()
        sendingModifiedPacket = true
        try {
            session.serverBound(packet)
        } finally {
            sendingModifiedPacket = false
        }
    }

    private fun handleAuthInput(packet: PlayerAuthInputPacket): Boolean {
        val eyePosition = packet.position ?: session.localPlayer.vec3Position
        if (!eyePosition.isFinite()) {
            resetAimState()
            return false
        }

        val referenceRotation = lastAimRotation ?: rawRotation(packet)

        val target = acquireTarget(eyePosition, referenceRotation) ?: run {
            resetAimState()
            return false
        }

        val targetPosition = target.aimPoint()
        val desiredRotation = rotationTo(eyePosition, targetPosition) ?: run {
            resetAimState()
            return false
        }
        if (!insideAimWindow(referenceRotation, desiredRotation)) {
            resetAimState()
            return false
        }

        val isNewEngage = lastAimRotation == null
        val currentAim = lastAimRotation
        val nextRotation = if (currentAim != null) rotateStep(currentAim, desiredRotation) else desiredRotation
        applyRotation(packet, nextRotation)
        lastAimRotation = nextRotation
        lockedTargetId = target.runtimeEntityId
        syncClientCamera(eyePosition, nextRotation, isNewEngage, target.runtimeEntityId)
        return true
    }

    private fun acquireTarget(eyePosition: Vector3f, currentRotation: Vector2f): Entity? {
        val locked = session.level.entityMap[lockedTargetId]
        if (locked != null && locked.isValidTarget(eyePosition)) {
            val rotation = rotationTo(eyePosition, locked.aimPoint())
            if (rotation != null && insideAimWindow(currentRotation, rotation)) {
                return locked
            }
        }

        val nearest = session.level.entityMap.values
            .asSequence()
            .filter { it.isValidTarget(eyePosition) }
            .mapNotNull { entity ->
                val rotation = rotationTo(eyePosition, entity.aimPoint()) ?: return@mapNotNull null
                if (!insideAimWindow(currentRotation, rotation)) return@mapNotNull null
                entity
            }
            .minByOrNull { it.distanceSq(eyePosition) }
        lockedTargetId = nearest?.runtimeEntityId ?: NO_TARGET
        return nearest
    }

    private fun Entity.isValidTarget(eyePosition: Vector3f): Boolean {
        if (this !is Player) return false
        if (runtimeEntityId == session.localPlayer.runtimeEntityId) return false
        if (uniqueEntityId == session.localPlayer.uniqueEntityId) return false
        if (uuid == session.localPlayer.uuid) return false
        if (username.isBlank()) return false
        if (!vec3Position.isFinite()) return false
        if (distanceSq(eyePosition) > range * range) return false
        if (health() <= 0f) return false
        return true
    }

    private fun Entity.aimPoint(): Vector3f {
        return Vector3f.from(posX, posY + AIM_HEIGHT_OFFSET, posZ)
    }

    private fun assistedStep(delta: Float, speed: Float): Float {
        if (abs(delta) <= AIM_DEADZONE) return 0f
        val maxStep = AIM_SMOOTH * speed / TICKS_PER_SECOND
        val limited = delta.coerceIn(-maxStep, maxStep)
        return if (abs(limited) > abs(delta)) delta else limited
    }

    private fun rotateStep(current: Vector2f, desired: Vector2f): Vector2f {
        val yawStep = assistedStep(angleDelta(current.y, desired.y), AIM_YAW_SPEED)
        val pitchStep = assistedStep(desired.x - current.x, AIM_PITCH_SPEED)
        return Vector2f.from(
            (current.x + pitchStep).coerceIn(-90f, 90f),
            normalizeYaw(current.y + yawStep),
        )
    }

    private fun applyRotation(packet: PlayerAuthInputPacket, rotation: Vector2f) {
        val clean = Vector2f.from(rotation.x.coerceIn(-90f, 90f), normalizeYaw(rotation.y))
        packet.rotation = Vector3f.from(clean.x, clean.y, clean.y)
        packet.interactRotation = clean
        packet.vehicleRotation = clean
        packet.cameraOrientation = cameraOrientation(clean)
        session.localPlayer.rotate(clean.y, clean.x, clean.y)
    }

    private fun syncClientCamera(
        eyePosition: Vector3f,
        rotation: Vector2f,
        isNewEngage: Boolean,
        targetId: Long,
    ) {
        if (!canSendPackets() || session.protocolVersion < CAMERA_INSTRUCTION_PROTOCOL) {
            clearClientCamera()
            return
        }

        val preset = findCameraPreset()
        if (preset == null) {
            aimEvent("camera set skipped: no preset")
            return
        }
        val clean = Vector2f.from(rotation.x.coerceIn(-90f, 90f), normalizeYaw(rotation.y))
        val yawRad = Math.toRadians(clean.y.toDouble())
        val cameraPosition = eyePosition.add(
            (-sin(yawRad) * CAMERA_FORWARD_OFFSET).toFloat(),
            CAMERA_Y_OFFSET,
            (cos(yawRad) * CAMERA_FORWARD_OFFSET).toFloat(),
        )

        syncControlScheme(enabled = true)

        val wasActive = cameraActive
        session.clientBound(CameraInstructionPacket().apply {
            setInstruction = CameraSetInstruction().apply {
                this.preset = preset
                ease = CameraSetInstruction.EaseData(CameraEase.LINEAR, CAMERA_EASE)
                pos = cameraPosition
                rot = clean
                defaultPreset = OptionalBoolean.of(false)
                isRemoveIgnoreStartingValues = true
            }
        })
        cameraActive = true
        if (!wasActive || isNewEngage) {
            aimEvent("engage target=$targetId preset=${preset.identifier} rot=$clean")
        }
    }

    private fun syncControlScheme(enabled: Boolean) {
        if (controlSchemeActive == enabled) return
        if (!canSendPackets()) return
        if (session.protocolVersion < CONTROL_SCHEME_PROTOCOL) return

        session.clientBound(ClientboundControlSchemeSetPacket().apply {
            scheme = if (enabled) {
                ControlScheme.CAMERA_RELATIVE
            } else {
                ControlScheme.LOCKED_PLAYER_RELATIVE_STRAFE
            }
        })
        controlSchemeActive = enabled
        aimEvent("control scheme -> ${if (enabled) "CAMERA_RELATIVE" else "LOCKED_PLAYER_RELATIVE_STRAFE"}")
    }

    private fun findCameraPreset(): NamedDefinition? {
        val registry = session.roseRelaySession.server.peer.codecHelper.cameraPresetDefinitions
        cameraPresetDefinition?.takeIf { registry.isRegistered(it) }?.let { return it }

        val definitions = (0 until MAX_CAMERA_PRESETS)
            .mapNotNull { runtimeId -> registry.getDefinition(runtimeId) }
        val definition = CAMERA_PRESET_PRIORITY.firstNotNullOfOrNull { identifier ->
            definitions.firstOrNull { it.identifier == identifier }
        } ?: definitions.firstOrNull()

        cameraPresetDefinition = definition
        return definition
    }

    private fun clearClientCamera(resetControlScheme: Boolean = true, force: Boolean = false) {
        val wasActive = cameraActive
        val protocol = if (canSendPackets()) session.protocolVersion else -1
        if ((wasActive || force) && protocol >= CAMERA_INSTRUCTION_PROTOCOL) {
            session.clientBound(CameraInstructionPacket().apply {
                setClear(true)
            })
            aimEvent("camera clear sent (wasActive=$wasActive force=$force)")
        } else if (wasActive) {
            aimEvent("camera clear skipped (relay not ready)")
        }

        if (resetControlScheme && protocol >= CONTROL_SCHEME_PROTOCOL) {
            syncControlScheme(enabled = false)
        }
        cameraPresetDefinition = null
        cameraActive = false
    }

    private fun canSendPackets(): Boolean {
        if (!isSessionCreated) return false
        return runCatching { session.protocolVersion }.isSuccess
    }

    private fun insideAimWindow(current: Vector2f, desired: Vector2f): Boolean {
        return abs(angleDelta(current.y, desired.y)) <= MAX_YAW_WINDOW &&
            abs(desired.x - current.x) <= MAX_PITCH_WINDOW
    }

    private fun rawRotation(packet: PlayerAuthInputPacket): Vector2f {
        val rotation = packet.rotation
        if (rotation != null && rotation.isFinite()) {
            return Vector2f.from(rotation.x.coerceIn(-90f, 90f), normalizeYaw(rotation.y))
        }

        val camera = packet.cameraOrientation
        if (camera != null && camera.isFinite()) {
            val horizontal = sqrt(camera.x * camera.x + camera.z * camera.z)
            if (horizontal > 0.0001f) {
                return Vector2f.from(
                    Math.toDegrees(-atan2(camera.y.toDouble(), horizontal.toDouble())).toFloat().coerceIn(-90f, 90f),
                    normalizeYaw(Math.toDegrees(atan2(-camera.x.toDouble(), camera.z.toDouble())).toFloat()),
                )
            }
        }

        return Vector2f.from(
            session.localPlayer.rotationPitch.coerceIn(-90f, 90f),
            normalizeYaw(session.localPlayer.rotationYaw),
        )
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
            (cos(yawRad) * horizontal).toFloat(),
        )
    }

    private fun Entity.health(): Float {
        return attributes[ATTRIBUTE_HEALTH]?.value
            ?: attributes[ATTRIBUTE_HEALTH_SHORT]?.value
            ?: DEFAULT_HEALTH
    }

    private fun resetAimState() {
        clearClientCamera(force = shouldForceCameraClear())
        lockedTargetId = NO_TARGET
        lastAimRotation = null
    }

    private fun resetState(forceClearCamera: Boolean = false) {
        clearClientCamera(force = forceClearCamera)
        lockedTargetId = NO_TARGET
        lastAimRotation = null
        sendingModifiedPacket = false
        controlSchemeActive = false
    }

    private fun shouldForceCameraClear(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastForcedCameraClearAt < CAMERA_CLEAR_THROTTLE_MS) return false
        lastForcedCameraClearAt = now
        return true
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

    private fun Vector3f.isFinite(): Boolean {
        return x.isFinite() && y.isFinite() && z.isFinite()
    }

    private companion object {
        const val NO_TARGET = -1L
        const val AIM_HEIGHT_OFFSET = 1.044f
        const val MAX_YAW_WINDOW = 160f
        const val MAX_PITCH_WINDOW = 85f
        const val MIN_TARGET_DISTANCE = 0.1f
        const val DEFAULT_HEALTH = 20f
        const val ATTRIBUTE_HEALTH = "minecraft:health"
        const val ATTRIBUTE_HEALTH_SHORT = "health"
        const val CAMERA_INSTRUCTION_PROTOCOL = 575
        const val CONTROL_SCHEME_PROTOCOL = 800
        const val MAX_CAMERA_PRESETS = 64
        const val CAMERA_EASE = 0f
        const val CAMERA_Y_OFFSET = 0f
        const val CAMERA_FORWARD_OFFSET = 0.34f
        const val CAMERA_CLEAR_THROTTLE_MS = 750L
        const val AIM_YAW_SPEED = 260f
        const val AIM_PITCH_SPEED = 210f
        const val AIM_SMOOTH = 0.72f
        const val AIM_DEADZONE = 0.08f
        const val TICKS_PER_SECOND = 20f
        private val CAMERA_PRESET_PRIORITY = arrayOf(
            "minecraft:free",
        )
    }
}
