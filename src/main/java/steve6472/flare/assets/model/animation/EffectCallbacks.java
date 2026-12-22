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
public class EffectCallbacks
{
    @Nullable public EffectCallback<SoundFrame> sound;
    @Nullable public EffectCallback<ParticleFrame> particle;

    public EffectCallbacks setSound(EffectCallback<SoundFrame> sound)
    {
        this.sound = sound;
        return this;
    }

    public EffectCallbacks setParticle(EffectCallback<ParticleFrame> particle)
    {
        this.particle = particle;
        return this;
    }
}
