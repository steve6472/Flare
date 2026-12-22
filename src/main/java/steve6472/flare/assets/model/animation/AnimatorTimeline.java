package steve6472.flare.assets.model.animation;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.doubles.DoubleObjectImmutablePair;
import it.unimi.dsi.fastutil.doubles.DoubleObjectPair;
import org.jetbrains.annotations.ApiStatus;
import steve6472.flare.assets.model.animation.keyframe.*;

import java.util.*;

/**
 * Created by steve6472
 * Date: 8/1/2026
 * Project: Flare <br>
 *
 */
public class AnimatorTimeline<T extends Keyframe>
{
    public interface Codecs
    {
        Codec<AnimatorTimeline<RotationFrame>> ROTATION = Codec.unboundedMap(Codec.STRING, RotationFrame.CODEC.codec()).xmap(AnimatorTimeline::new, AnimatorTimeline::toMap);
        Codec<AnimatorTimeline<PositionFrame>> POSITION = Codec.unboundedMap(Codec.STRING, PositionFrame.CODEC.codec()).xmap(AnimatorTimeline::new, AnimatorTimeline::toMap);
        Codec<AnimatorTimeline<ScaleFrame>> SCALE = Codec.unboundedMap(Codec.STRING, ScaleFrame.CODEC.codec()).xmap(AnimatorTimeline::new, AnimatorTimeline::toMap);

        Codec<AnimatorTimeline<SoundFrame>> SOUND = Codec.unboundedMap(Codec.STRING, SoundFrame.CODEC.codec()).xmap(AnimatorTimeline::new, AnimatorTimeline::toMap);
        Codec<AnimatorTimeline<ParticleFrame>> PARTICLE = Codec.unboundedMap(Codec.STRING, ParticleFrame.CODEC.codec()).xmap(AnimatorTimeline::new, AnimatorTimeline::toMap);
    }

    private final double[] entryTimes;
    private final T[] entries;

    public AnimatorTimeline(Map<String, T> map)
    {
        if (map.isEmpty())
            throw new IllegalStateException("Animator timeline is empty");

        List<DoubleObjectPair<T>> sortingList = new ArrayList<>(map.size());
        map.forEach((key, list) -> sortingList.add(new DoubleObjectImmutablePair<>(Double.parseDouble(key), list)));
        sortingList.sort(Comparator.comparingDouble(DoubleObjectPair::leftDouble));
        entryTimes = new double[sortingList.size()];
        //noinspection unchecked
        entries = (T[]) new Keyframe[sortingList.size()];

        for (int i = 0; i < sortingList.size(); i++)
        {
            DoubleObjectPair<T> pair = sortingList.get(i);
            entryTimes[i] = pair.leftDouble();
            entries[i] = pair.right();
        }
    }

    private Map<String, T> toMap()
    {
        Map<String, T> map = new HashMap<>(entries.length);
        for (int i = 0; i < entryTimes.length; i++)
        {
            map.put(Double.toString(entryTimes[i]), entries[i]);
        }
        return map;
    }

    public double[] entryTimes()
    {
        return entryTimes;
    }

    public T[] entries()
    {
        return entries;
    }

    public double getTimeForIndex(int index)
    {
        return entryTimes[Math.clamp(index, 0, entryTimes.length - 1)];
    }

    public T getEntryForIndex(int index)
    {
        return entries[Math.clamp(index, 0, entries.length - 1)];
    }

    @Override
    public String toString()
    {
        return "Timeline{" + "entryTimes=" + Arrays.toString(entryTimes) + ", entries=" + Arrays.toString(entries) + '}';
    }
}
