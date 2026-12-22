package steve6472.flare.assets.model.animation;

import steve6472.flare.assets.model.animation.keyframe.*;

/**
 * Created by steve6472
 * Date: 9/19/2026
 * Project: Flare <br>
 *
 */
public class EffectSteppers
{
    public final Entry<SoundFrame> sound;
    public final Entry<ParticleFrame> particle;

    public EffectSteppers(EffectAnimator effectAnimator)
    {
        this.sound = effectAnimator.sound().map(Entry::new).orElse(null);
        this.particle = effectAnimator.particle().map(Entry::new).orElse(null);
    }

    public void reset(AnimationDirection direction)
    {
        if (sound != null) sound.reset(direction);
        if (particle != null) particle.reset(direction);
    }

    public static class Entry<T extends Keyframe>
    {
        public final TimelineStepper<T> stepper;
        public boolean hasExecutedFirstEffect;

        private Entry(AnimatorTimeline<T> timeline)
        {
            this.stepper = new TimelineStepper<>(timeline);
        }

        private void reset(AnimationDirection direction)
        {
            stepper.reset(direction);
            hasExecutedFirstEffect = false;
        }
    }
}
