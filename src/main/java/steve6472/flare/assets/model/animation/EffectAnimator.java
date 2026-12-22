package steve6472.flare.assets.model.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import steve6472.flare.assets.model.animation.keyframe.ParticleFrame;
import steve6472.flare.assets.model.animation.keyframe.SoundFrame;

import java.util.Optional;

/**
 * Created by steve6472
 * Date: 12/17/2026
 * Project: Flare <br>
 *
 */
public record EffectAnimator(
    Optional<AnimatorTimeline<SoundFrame>> sound,
    Optional<AnimatorTimeline<ParticleFrame>> particle)
{
    public static final Codec<EffectAnimator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        AnimatorTimeline.Codecs.SOUND.optionalFieldOf("sound").forGetter(EffectAnimator::sound),
        AnimatorTimeline.Codecs.PARTICLE.optionalFieldOf("particle").forGetter(EffectAnimator::particle)
    ).apply(instance, EffectAnimator::new));

    public boolean isEmpty()
    {
        return sound.isEmpty() && particle.isEmpty();
    }

    public int size()
    {
        return (sound.isPresent() ? 1 : 0) + (particle.isPresent() ? 1 : 0);
    }

    public static final EffectAnimator EMPTY = new EffectAnimator(Optional.empty(), Optional.empty());
}
