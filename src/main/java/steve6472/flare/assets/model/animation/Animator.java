package steve6472.flare.assets.model.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jetbrains.annotations.NotNull;
import steve6472.flare.assets.model.animation.keyframe.PositionFrame;
import steve6472.flare.assets.model.animation.keyframe.RotationFrame;
import steve6472.flare.assets.model.animation.keyframe.ScaleFrame;

import java.util.Optional;

public record Animator(
    Optional<AnimatorTimeline<RotationFrame>> rotation,
    Optional<AnimatorTimeline<PositionFrame>> position,
    Optional<AnimatorTimeline<ScaleFrame>> scale,
    boolean rotationGlobal,
    boolean quaternionInterpolation)
{
    public static final Codec<Animator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        AnimatorTimeline.Codecs.ROTATION.optionalFieldOf("rotation").forGetter(Animator::rotation),
        AnimatorTimeline.Codecs.POSITION.optionalFieldOf("position").forGetter(Animator::position),
        AnimatorTimeline.Codecs.SCALE.optionalFieldOf("scale").forGetter(Animator::scale),
        Codec.BOOL.optionalFieldOf("rotation_global", false).forGetter(Animator::rotationGlobal),
        Codec.BOOL.optionalFieldOf("quaternion_interpolation", true).forGetter(Animator::quaternionInterpolation)
    ).apply(instance, Animator::new));
}