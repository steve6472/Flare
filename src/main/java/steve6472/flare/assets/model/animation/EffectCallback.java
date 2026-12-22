package steve6472.flare.assets.model.animation;

import org.jetbrains.annotations.Nullable;
import steve6472.flare.assets.model.animation.keyframe.Keyframe;

import javax.annotation.Nonnull;

/**
 * Created by steve6472
 * Date: 12/21/2026
 * Project: Flare <br>
 *
 */
@FunctionalInterface
public interface EffectCallback<T extends Keyframe>
{
    void accept(@Nonnull ModelAnimator modelAnimator, @Nullable Object userData, @Nonnull T frame);
}
