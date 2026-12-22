package steve6472.flare.assets.model.animation;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import steve6472.flare.assets.model.animation.keyframe.PositionFrame;
import steve6472.flare.assets.model.animation.keyframe.RotationFrame;
import steve6472.flare.assets.model.animation.keyframe.ScaleFrame;

import java.util.UUID;

/**
 * Created by steve6472
 * Date: 9/19/2026
 * Project: Flare <br>
 *
 */
public class ElementSteppers
{
    public final TimelineStepper<RotationFrame> rotation;
    public final TimelineStepper<PositionFrame> position;
    public final TimelineStepper<ScaleFrame> scale;
    public final Vector3fc pivot;
    public final int boneIndex;
    /// Used only for debug
    public final UUID uuid;

    public ElementSteppers(Animator animator, Vector3f pivot, int boneIndex, UUID uuid)
    {
        this.rotation = animator.rotation().map(TimelineStepper::new).orElse(null);
        this.position = animator.position().map(TimelineStepper::new).orElse(null);
        this.scale = animator.scale().map(TimelineStepper::new).orElse(null);
        this.pivot = pivot;
        this.boneIndex = boneIndex;
        this.uuid = uuid;
    }

    public void reset(AnimationDirection direction)
    {
        if (rotation != null) rotation.reset(direction);
        if (position != null) position.reset(direction);
        if (scale != null) scale.reset(direction);
    }
}
