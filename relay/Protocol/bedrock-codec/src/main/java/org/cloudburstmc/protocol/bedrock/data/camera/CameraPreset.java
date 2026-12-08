package org.cloudburstmc.protocol.bedrock.data.camera;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.cloudburstmc.math.vector.Vector2f;
import org.cloudburstmc.math.vector.Vector3f;
import org.cloudburstmc.protocol.bedrock.data.ControlScheme;
import org.cloudburstmc.protocol.common.util.OptionalBoolean;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CameraPreset {
    private String identifier;
    @Builder.Default
    private String parentPreset = "";

    private Vector3f pos;
    private Float yaw;
    private Float pitch;



    private Vector2f viewOffset;



    private Float radius;



    private Float minYawLimit;



    private Float maxYawLimit;
    private CameraAudioListener listener;
    @Builder.Default
    private OptionalBoolean playEffect = OptionalBoolean.empty();



    private Float rotationSpeed;



    @Builder.Default
    private OptionalBoolean snapToTarget = OptionalBoolean.empty();



    private Vector3f entityOffset;



    private Vector2f horizontalRotationLimit;



    private Vector2f verticalRotationLimit;



    @Builder.Default
    private OptionalBoolean continueTargeting = OptionalBoolean.empty();




    @Builder.Default
    private OptionalBoolean alignTargetAndCameraForward = OptionalBoolean.empty();



    private Float blockListeningRadius;



    private CameraAimAssistPreset aimAssistPreset;



    @Nullable
    private ControlScheme controlScheme;



    private boolean applyInheritedStartingRotation;



    @Nullable
    private Vector2f startingRotation;

    @Deprecated
    public CameraPreset(String identifier, String parentPreset, Vector3f pos, Float yaw, Float pitch, Vector2f viewOffset, Float radius, Float minYawLimit, Float maxYawLimit, CameraAudioListener listener, OptionalBoolean playEffect, Float rotationSpeed, OptionalBoolean snapToTarget, Vector3f entityOffset, Vector2f horizontalRotationLimit, Vector2f verticalRotationLimit, OptionalBoolean continueTargeting, OptionalBoolean alignTargetAndCameraForward, Float blockListeningRadius, CameraAimAssistPreset aimAssistPreset, ControlScheme controlScheme) {
        this.identifier = identifier;
        this.parentPreset = parentPreset;
        this.pos = pos;
        this.yaw = yaw;
        this.pitch = pitch;
        this.viewOffset = viewOffset;
        this.radius = radius;
        this.minYawLimit = minYawLimit;
        this.maxYawLimit = maxYawLimit;
        this.listener = listener;
        this.playEffect = playEffect;
        this.rotationSpeed = rotationSpeed;
        this.snapToTarget = snapToTarget;
        this.entityOffset = entityOffset;
        this.horizontalRotationLimit = horizontalRotationLimit;
        this.verticalRotationLimit = verticalRotationLimit;
        this.continueTargeting = continueTargeting;
        this.alignTargetAndCameraForward = alignTargetAndCameraForward;
        this.blockListeningRadius = blockListeningRadius;
        this.aimAssistPreset = aimAssistPreset;
        this.controlScheme = controlScheme;
    }
}
