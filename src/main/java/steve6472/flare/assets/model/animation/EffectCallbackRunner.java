package steve6472.flare.assets.model.animation;

import org.jetbrains.annotations.Nullable;
import steve6472.flare.assets.model.animation.keyframe.ParticleFrame;
import steve6472.flare.assets.model.animation.keyframe.SoundFrame;

/**
 * Created by steve6472
 * Date: 12/21/2026
 * Project: Flare <br>
 *
 */
public class EffectCallbackRunner
{
    @Nullable Object userData;
    @Nullable ModelAnimator modelAnimator;
    @Nullable EffectCallback<SoundFrame> sound;
    @Nullable EffectCallback<ParticleFrame> particle;

    void runSound(SoundFrame sound)
    {
        if (this.sound != null && this.modelAnimator != null)
            this.sound.accept(modelAnimator, userData, sound);
    }

    void runParticle(ParticleFrame particle)
    {
        if (this.particle != null && this.modelAnimator != null)
            this.particle.accept(modelAnimator, userData, particle);
    }
}
