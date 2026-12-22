package steve6472.flare.assets.model.animation;

import steve6472.flare.assets.model.animation.keyframe.Keyframe;
import steve6472.flare.util.DoubleUtil;

/**
 * Created by steve6472
 * Date: 9/12/2026
 * Project: Flare <br>
 * Efficiently steps through the timeline without binary search
 */
public class TimelineStepper<T extends Keyframe>
{
    private final AnimatorTimeline<T> timeline;
    private int lastIndex = 0;

    public TimelineStepper(AnimatorTimeline<T> timeline)
    {
        this.timeline = timeline;
    }

    /// Given time of 0.2 and entryTimes of [0.0, 0.5, 1.0], the return will be 0.0 as it's to the left while not going over the next entry
    private int getEntryForTimeForward(double time)
    {
        while (lastIndex + 1 < timeline.entryTimes().length && DoubleUtil.greaterOrEquals(time, timeline.entryTimes()[lastIndex + 1]))
        {
            lastIndex++;
        }

        return lastIndex;
    }

    /// Given time of 0.8 and entryTimes of [0.0, 0.5, 1.0], the return will be 0.5 as it's to the right while not going under the previous entry.
    private int getEntryForTimeReverse(double time)
    {
        while (lastIndex > 0 && time < timeline.entryTimes()[lastIndex])
        {
            lastIndex--;
        }

        return lastIndex;
    }

    public int getEntryForTime(AnimationDirection direction, double time)
    {
        if (direction == AnimationDirection.FORWARD)
            return getEntryForTimeForward(time);
        else
            return getEntryForTimeReverse(time);
    }

    public AnimatorTimeline<T> timeline()
    {
        return timeline;
    }

    private void reset()
    {
        lastIndex = 0;
    }

    private void resetForReverse()
    {
        lastIndex = timeline.entryTimes().length - 1;
    }

    public int getLastIndex()
    {
        return lastIndex;
    }

    public void reset(AnimationDirection direction)
    {
        if (direction == AnimationDirection.FORWARD)
            reset();
        else
            resetForReverse();
    }
}
