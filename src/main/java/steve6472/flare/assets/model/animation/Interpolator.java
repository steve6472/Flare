package steve6472.flare.assets.model.animation;

import com.mojang.datafixers.util.Pair;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml2.Double2;
import org.joml2.Double3;
import org.joml2.Float3;
import org.joml2.Joml;
import steve6472.flare.assets.model.animation.keyframe.EitherOrVec3Keyframe;
import steve6472.orlang.OrlangEnvironment;
import steve6472.orlang.codec.OrVec3;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * Created by steve6472
 * Date: 11/26/2026
 * Project: Flare <br>
 *
 */
class Interpolator
{
    static final double NO_NEXT_FRAME = -1;

    /// Controls how many times the binary search for specific value runs in bezier animations
    /// Higher values mean smaller error -> smoother animation
    /// TODO: could be made a setting
    private static final int SEARCH_COUNT = 12;
    private static final double[] SEARCH_MODIFIERS = new double[SEARCH_COUNT];

    static
    {
        double d = 0.25d;
        for (int i = 0; i < SEARCH_COUNT; i++)
        {
            SEARCH_MODIFIERS[i] = d;
            d /= 2d;
        }
    }

    static Vector3f applyFrames(TimelineStepper<? extends EitherOrVec3Keyframe> ticker, double ticks, int entry, OrlangEnvironment environment, AnimationTicker.FrameSide side)
    {
        EitherOrVec3Keyframe currentPosition = ticker.timeline().getEntryForIndex(entry);
        if (currentPosition == null)
            return null;

        Vector3f transform;
        EitherOrVec3Keyframe nextPosition = ticker.timeline().getEntryForIndex(entry + 1);

        if (ticks == NO_NEXT_FRAME)
        {
            EitherOrVec3Keyframe previous = ticker.timeline().getEntryForIndex(entry);
            OrVec3 orVec3 = getSide(previous, side);
            orVec3.evaluate(environment);
            transform = new Vector3f(orVec3.fx(), orVec3.fy(), orVec3.fz());
            if (CurveDebug.ENABLE_CURVE_DEBUG)
            {
                CurveDebug.addEnd(transform.x(), transform.y(), transform.z());
            }
        }
        else if (currentPosition.interpolation().isStep())
        {
            OrVec3 fromPositionFrame = getSide(currentPosition, AnimationTicker.FrameSide.AFTER);
            Vector3d vecRight = fromPositionFrame.evaluateAndGet(environment);
            if (CurveDebug.ENABLE_CURVE_DEBUG)
            {
                CurveDebug.addStep(vecRight.x(), vecRight.y(), vecRight.z());
            }
            transform = new Vector3f(vecRight);
        } else if (currentPosition.interpolation().isLinear() && (nextPosition.interpolation().isLinear() || nextPosition.interpolation().isStep()))
        {
            transform = getLinear(ticks, entry, ticker.timeline(), environment);
        } else if (currentPosition.interpolation().isCatmullRom() || nextPosition.interpolation().isCatmullRom())
        {
            transform = getSmooth(ticks, entry, ticker.timeline(), environment);
        } else if (currentPosition.interpolation().isBezier() || nextPosition.interpolation().isBezier())
        {
            transform = getBezier(ticks, entry, ticker.timeline(), environment);
        } else
        {
            throw new RuntimeException("Illegal State of keyframes: " + currentPosition.interpolation() + ", " + nextPosition.interpolation());
        }

        return transform;
    }

    private static OrVec3 getSide(EitherOrVec3Keyframe frame, AnimationTicker.FrameSide side)
    {
        Optional<OrVec3> single = frame.value().right();
        if (single.isPresent())
            return single.get();

        Optional<Pair<OrVec3, OrVec3>> split = frame.value().left();
        if (split.isEmpty()) // Should never actually happen
            throw new IllegalStateException("keyframe contains invalid data");

        Pair<OrVec3, OrVec3> pair = split.get();
        return side == AnimationTicker.FrameSide.BEFORE ? pair.getFirst() : pair.getSecond();
    }

    private static Vector3f getLinear(double ticks, int previousIndex, AnimatorTimeline<? extends EitherOrVec3Keyframe> timeline, OrlangEnvironment environment)
    {
        EitherOrVec3Keyframe previous = timeline.getEntryForIndex(previousIndex);
        EitherOrVec3Keyframe next = timeline.getEntryForIndex(previousIndex + 1);

        if (previous == next)
            throw new RuntimeException("Why are we here, ticks == NO_NEXT_FRAME should have taken care of this...");

        OrVec3 left = getSide(previous, AnimationTicker.FrameSide.AFTER);
        OrVec3 right = getSide(next, AnimationTicker.FrameSide.BEFORE);

        Vector3d vecLeft = left.evaluateAndGet(environment);
        Vector3d vecRight = right.evaluateAndGet(environment);

        Vector3d lerp = vecLeft.lerp(vecRight, ticks);

        if (CurveDebug.ENABLE_CURVE_DEBUG)
        {
            CurveDebug.addLerp(lerp.x(), lerp.y(), lerp.z());
        }

        return new Vector3f(lerp);
    }

    private static OrVec3[] getRight(AnimatorTimeline<? extends EitherOrVec3Keyframe> timeline, int startIndex)
    {
        EitherOrVec3Keyframe first = timeline.getEntryForIndex(startIndex);

        if (first.value().right().isPresent())
        {
            return new OrVec3[] {
                getSide(first, AnimationTicker.FrameSide.BEFORE),
                getSide(timeline.getEntryForIndex(startIndex + 1), AnimationTicker.FrameSide.BEFORE)
            };
        } else
        {
            Optional<Pair<OrVec3, OrVec3>> left = first.value().left();
            if (left.isEmpty())
                throw new IllegalStateException("keyframe contains invalid data");
            OrVec3 orVec3 = left.get().getFirst();
            return new OrVec3[] {
                orVec3, orVec3
            };
        }
    }

    private static Vector3f getSmooth(double ticks, int previousIndex, AnimatorTimeline<? extends EitherOrVec3Keyframe> timeline, OrlangEnvironment environment)
    {
        EitherOrVec3Keyframe previous = timeline.getEntryForIndex(previousIndex);
        EitherOrVec3Keyframe next = timeline.getEntryForIndex(previousIndex + 1);

        if (previous == next)
            throw new RuntimeException("Why are we here, ticks == NO_NEXT_FRAME should have taken care of this...");

        OrVec3 lefter;
        OrVec3 left;
        OrVec3 right;
        OrVec3 righter;

        // Special case for some fucking bullshit that just looks wrong
        if (previous.value().left().isPresent())
        {
            lefter = previous.value().left().get().getSecond();
            OrVec3[] r = getRight(timeline, previousIndex + 1);
            left = r[0];
            right = r[1];
            righter = r[1];
        } else
        {
            lefter = getSide(timeline.getEntryForIndex(previousIndex - 1), AnimationTicker.FrameSide.AFTER);
            left = getSide(previous, AnimationTicker.FrameSide.AFTER);
            OrVec3[] r = getRight(timeline, previousIndex + 1);
            right = r[0];
            righter = r[1];
        }

        // evaluate only different ones
        Stream.of(lefter, left, right, righter).distinct().forEach(v -> v.evaluate(environment));

        // As much as I hate doing this, it's more convinient
        Double3 vecLefter = toNewJoml(lefter.get());
        Double3 vecLeft = toNewJoml(left.get());
        Double3 vecRight = toNewJoml(right.get());
        Double3 vecRighter = toNewJoml(righter.get());

        Double3 double3 = vecLefter.catmullRom(vecLeft, vecRight, vecRighter, ticks);
        Float3 aFloat = double3.toFloat();

        if (CurveDebug.ENABLE_CURVE_DEBUG)
        {
            CurveDebug.addSmooth(double3.x(), double3.y(), double3.z());
        }

        return new Vector3f(aFloat.x(), aFloat.y(), aFloat.z());
    }

    private static Double3 toNewJoml(Vector3d old)
    {
        return Joml.double3(old.x, old.y, old.z);
    }

    private static Vector3f getBezier(double ticks, int previousIndex, AnimatorTimeline<? extends EitherOrVec3Keyframe> timeline, OrlangEnvironment environment)
    {
        EitherOrVec3Keyframe previous = timeline.getEntryForIndex(previousIndex);
        EitherOrVec3Keyframe next = timeline.getEntryForIndex(previousIndex + 1);

        if (previous == next)
            throw new RuntimeException("Why are we here, ticks == NO_NEXT_FRAME should have taken care of this...");

        OrVec3 left = getSide(previous, AnimationTicker.FrameSide.AFTER);
        OrVec3 right = getSide(next, AnimationTicker.FrameSide.BEFORE);

        Vector3d valPrevious = left.evaluateAndGet(environment);
        Vector3d valNext = right.evaluateAndGet(environment);

        Vector3f result = new Vector3f();

        double timePrevious = timeline.getTimeForIndex(previousIndex);
        double timeNext = timeline.getTimeForIndex(previousIndex + 1);
        double timeGap = timeNext - timePrevious;
        double time = jsLerp(timePrevious, timeNext, ticks);

        // First choice
        double[] timeHandleBefore = {
            jsClamp(previous.bezierData().rightTime().get(0), 0, timeGap),
            jsClamp(previous.bezierData().rightTime().get(1), 0, timeGap),
            jsClamp(previous.bezierData().rightTime().get(2), 0, timeGap)
        };
        double[] timeHandleAfter = {
            jsClamp(next.bezierData().leftTime().get(0), -timeGap, 0),
            jsClamp(next.bezierData().leftTime().get(1), -timeGap, 0),
            jsClamp(next.bezierData().leftTime().get(2), -timeGap, 0)
        };

        double[] timeSearch = {0.5, 0.5, 0.5};

        for (int j = 0; j < SEARCH_COUNT; j++)
        {
            // Iterate 3x for each axis (xyz)
            for (int i = 0; i < 3; i++)
            {
                Double2 output = new Double2(timePrevious, valPrevious.get(i))
                    .bezier(timePrevious + timeHandleBefore[i], valPrevious.get(i) + previous.bezierData().rightValue().get(i),
                        timeNext + timeHandleAfter[i], valNext.get(i) + next.bezierData().leftValue().get(i),
                        timeNext, valNext.get(i),
                        timeSearch[i]);

                if (j == SEARCH_COUNT - 1)
                {
                    result.setComponent(i, (float) output.y());
                } else if (output.x() < time)
                {
                    timeSearch[i] += SEARCH_MODIFIERS[j];
                } else if (output.x() > time)
                {
                    timeSearch[i] -= SEARCH_MODIFIERS[j];
                }
            }
        }

        if (CurveDebug.ENABLE_CURVE_DEBUG)
        {
            CurveDebug.addBezier(result.x(), result.y(), result.z());
        }

        return result;

        // The original code directly ported from BlockBench source code
        /*

        Double2[][] points = new Double2[AXIS_COUNT][];
        for (int i = 0; i < AXIS_COUNT; i++)
        {
            points[i] = new Double2[201];
        }

        for (int i = 0; i < AXIS_COUNT; i++)
        {
            double timeHandleBefore = jsClamp(previous.bezierData().rightTime().get(i), 0, timeGap);
            double timeHandleAfter = jsClamp(next.bezierData().leftTime().get(i), -timeGap, 0);

            for (int j = 0; j < 201; j++)
            {
                Double2 output = new Double2(timePrevious, valPrevious.get(i))
                    .bezier(timePrevious + timeHandleBefore, valPrevious.get(i) + previous.bezierData().rightValue().get(i),
                        timeNext + timeHandleAfter, valNext.get(i) + next.bezierData().leftValue().get(i),
                        timeNext, valNext.get(i),
                        j / 200f);
                points[i][j] = output;
            }
        }

        Double2[] closest = new Double2[AXIS_COUNT];
        double[] closestDiff = new double[AXIS_COUNT];
        Arrays.fill(closestDiff, Double.POSITIVE_INFINITY);
        for (int i = 0; i < AXIS_COUNT; i++)
        {
            Double2[] axisPoints = points[i];
            for (Double2 axisPoint : axisPoints)
            {
                double diff = Math.abs(axisPoint.x() - time);
                if (diff < closestDiff[i])
                {
                    closestDiff[i] = diff;
                    closest[i] = axisPoint;
                }
            }
        }

        Double2[] secondClosest = new Double2[AXIS_COUNT];
        Arrays.fill(closestDiff, Double.POSITIVE_INFINITY);
        for (int i = 0; i < AXIS_COUNT; i++)
        {
            Double2[] axisPoints = points[i];
            for (Double2 axisPoint : axisPoints)
            {
                if (axisPoint == closest[i]) continue;
                double diff = Math.abs(axisPoint.x() - time);
                if (diff < closestDiff[i])
                {
                    closestDiff[i] = diff;
                    secondClosest[i] = closest[i];
                    secondClosest[i] = axisPoint;
                }
            }
        }

        for (int i = 0; i < AXIS_COUNT; i++)
        {
            double resultValue = jsLerp(closest[i].y(), secondClosest[i].y(), jsClamp(jsGetLerp(closest[i].x(), secondClosest[i].x(), time), 0, 1));
            result.setComponent(i, (float) resultValue);
        }

        curve.add(Joml.double3(time, result.y, BEZIER));

        // If ever uncommented, move this method outside of this method
        private static double jsGetLerp(double a, double b, double m)
        {
            return (m - a) / (b - a);
        }

        return result.mul(ANIM_SCALE);*/
    }

    private static double jsClamp(double number, double min, double max)
    {
        if (number > max) number = max;
        if (number < min || Double.isNaN(number)) number = min;
        return number;
    }

    private static double jsLerp(double a, double b, double m)
    {
        return a + (b - a) * m;
    }
}
