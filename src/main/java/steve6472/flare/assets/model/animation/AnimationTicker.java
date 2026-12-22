package steve6472.flare.assets.model.animation;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml2.*;
import steve6472.core.registry.Holder;
import steve6472.flare.FlareConstants;
import steve6472.flare.assets.model.Model;
import steve6472.flare.assets.model.ModelBone;
import steve6472.flare.assets.model.animation.controller.AnimationQuery;
import steve6472.flare.assets.model.animation.keyframe.EitherOrVec3Keyframe;
import steve6472.flare.assets.model.animation.keyframe.Keyframe;
import steve6472.flare.tracy.FlareProfiler;
import steve6472.flare.tracy.Profiler;
import steve6472.orlang.OrlangEnvironment;

import java.lang.Math;
import java.util.*;
import java.util.function.Consumer;

/**
 * Created by steve6472
 * Date: 9/16/2026
 * Project: Flare <br>
 *
 */
public class AnimationTicker
{
    private final Holder<Model> model;
    private final Animation animation;
    /// Stores steppers for only animated elements in this animation
    private final ElementSteppers[] steppers;
    private final EffectSteppers effectSteppers;
    private final EffectCallbackRunner effectCallbacks;
    /// Stores matricies for all elements in the model
    private final Matrix4f[] resultingMatricies;
    public AnimationDirection direction = AnimationDirection.FORWARD;

    public Runnable endOnceCallback;
    public Runnable endHoldCallback;
    public Runnable loopRestartCallback;

    /// All scale/position calculation have to be multiplied by this constant
    /// This can not be done by scaling the output from Blockbench
    /// because math equations exist
    private static final float ANIM_SCALE = 1f / 16f;
    private static final float ANIM_ROT_SCALE = FlareConstants.DEG_TO_RAD;

    private static final double TIME_SCALE = 1d;

    @FunctionalInterface
    interface TimeFunction
    {
        double apply(float frameTime, AnimationDirection direction, double scale);
    }

    @SuppressWarnings("unused")
    interface TimeFunctions
    {
        TimeFunction NORMAL = (frameTime, direction, scale) -> direction == AnimationDirection.FORWARD ? frameTime * scale : -frameTime * scale;
        TimeFunction SET_STEP_TICK = (_, direction, _) -> direction == AnimationDirection.FORWARD ? 0.01 : -0.01;
        TimeFunction SET_STEP_TENTH_TICK = (_, direction, _) -> direction == AnimationDirection.FORWARD ? 0.001 : -0.001;
    }

    double time = 0;
    boolean finished = false;
    private static final TimeFunction TIME_FUNCTION = TimeFunctions.NORMAL;

    public AnimationTicker(EffectCallbackRunner effectCallbacks, Holder<Model> model, Animation animation)
    {
        this.effectCallbacks = effectCallbacks;
        this.model = model;
        this.animation = animation;

        steppers = new ElementSteppers[animation.animators().size()];
        resultingMatricies = new Matrix4f[model.value().bones().size()];
        int i = 0;
        for (ModelBone bone : model.value().bones())
        {
            resultingMatricies[bone.index()] = new Matrix4f();
            Animator animator = animation.animators().get(bone.uuid());
            if (animator != null)
            {
                ElementSteppers elementSteppers = new ElementSteppers(animator, model.value().getBone(bone.uuid()).pivot(), bone.index(), bone.uuid());
                steppers[i] = elementSteppers;
                i++;
            }
        }

        if (!animation.effects().isEmpty())
        {
            effectSteppers = new EffectSteppers(animation.effects());
        } else
        {
            effectSteppers = null;
        }

        // Uncomment for backwards direction
        // backwards();

        if (CurveDebug.ENABLE_CURVE_DEBUG)
        {
            CurveDebug.update(time, model);
        }
    }

    public void backwards()
    {
        direction = AnimationDirection.BACKWARD;
        reset();
        time = animation.length();
    }

    public void tickFrame(OrlangEnvironment environment, float frameTime)
    {
        Profiler profiler = FlareProfiler.frame();
        // Loop
        profiler.push("tick");
        profiler.push("handleTime");
        handleTime(frameTime);
        profiler.popPush("updateQuery");
        updateQueryTime(environment);

        // TODO: optimization for finished animations - upon finishing set the results of createMatricies to resultingMatricies and return that, do not tickAnimators
        // Tick animator tickers
        profiler.popPush("tickAnimators");
        tickAnimators(environment);
        profiler.pop();
        profiler.pop();
    }

    private void handleTime(float frameTime)
    {
        if (finished)
        {
            return;
        }

        time += TIME_FUNCTION.apply(frameTime, direction, TIME_SCALE);
        if (CurveDebug.ENABLE_CURVE_DEBUG)
        {
            CurveDebug.update(time, model);
        }

        switch (animation.loop())
        {
            case ONCE ->
            {
                if (time < 0 || time > animation.length())
                {
                    reset();
                    finished = true;
                    time = direction == AnimationDirection.FORWARD ? 0 : animation.length();
                    if (endOnceCallback != null)
                        endOnceCallback.run();
                }
            }
            case HOLD_LAST_FRAME ->
            {
                if (time < 0)
                {
                    time = 0;
                    finished = true;
                    if (endHoldCallback != null)
                        endHoldCallback.run();
                }

                if (time > animation.length())
                {
                    time = animation.length();
                    finished = true;
                    if (endHoldCallback != null)
                        endHoldCallback.run();
                }
            }
            case LOOP ->
            {
                if (time < 0)
                {
                    time = animation.length();
                    if (CurveDebug.ENABLE_CURVE_DEBUG)
                    {
                        CurveDebug.update(time, model);
                    }
                    reset();

                    if (CurveDebug.ENABLE_CURVE_DEBUG)
                    {
                        CurveDebug.gather();
                    }

                    if (loopRestartCallback != null)
                        loopRestartCallback.run();
                }

                if (time > animation.length())
                {
                    time %= animation.length();
                    if (CurveDebug.ENABLE_CURVE_DEBUG)
                    {
                        CurveDebug.update(time, model);
                    }
                    reset();

                    if (CurveDebug.ENABLE_CURVE_DEBUG)
                    {
                        CurveDebug.gather();
                    }

                    if (loopRestartCallback != null)
                        loopRestartCallback.run();
                }
            }
        }
    }

    private void updateQueryTime(OrlangEnvironment environment)
    {
        if (environment.queryFunctionSet instanceof AnimationQuery animationQuery)
        {
            animationQuery.setAnimTime(time);
        }
    }

    enum FrameSide
    {
        BEFORE, AFTER
    }

    private void tickAnimators(OrlangEnvironment environment)
    {
        for (ElementSteppers steppers : this.steppers)
        {
            UUID uuid = steppers.uuid;
            Vector3f rotation = tickStepper(uuid, environment, steppers.rotation, "ROT");
            Vector3f position = tickStepper(uuid, environment, steppers.position, "POS");
            Vector3f scale = tickStepper(uuid, environment, steppers.scale, "SCL");

            Matrix4f matrix4f = resultingMatricies[steppers.boneIndex];
            matrix4f.identity();

            if (rotation != null)
            {
                rotation.mul(ANIM_ROT_SCALE, rotation);

                FloatQuat floatQuat = FloatQuat.makeRotationXYZ(rotation.x, rotation.y, rotation.z);
                Quaternionf quat = new Quaternionf(floatQuat.x(), floatQuat.y(), floatQuat.z(), floatQuat.w());

                matrix4f.rotateAround(quat, steppers.pivot.x(), steppers.pivot.y(), steppers.pivot.z());
            }

            if (position != null)
            {
                matrix4f.translateLocal(position.mul(ANIM_SCALE));
            }

            if (scale != null)
            {
                matrix4f.scaleAroundLocal(scale.x, scale.y, scale.z, steppers.pivot.x(), steppers.pivot.y(), steppers.pivot.z());
            }
        }

        if (effectSteppers != null)
        {
            tickEffectStepper(effectSteppers.sound, effectCallbacks::runSound);
            tickEffectStepper(effectSteppers.particle, effectCallbacks::runParticle);
        }
    }

    private <T extends Keyframe> void tickEffectStepper(@Nullable EffectSteppers.Entry<T> entry, Consumer<T> callback)
    {
        if (entry == null)
            return;

        // Stupid edge case when keyframe exists last, it won't trigger otherwise
        if (time == 0)
        {
            AnimatorTimeline<?> timeline = entry.stepper.timeline();
            if (timeline.getTimeForIndex(timeline.entries().length) == animation.length())
            {
                T effect = entry.stepper.timeline().getEntryForIndex(timeline.entries().length);
                callback.accept(effect);
                if (CurveDebug.ENABLE_CURVE_DEBUG)
                {
                    CurveDebug.addMajorToNextPoint(new CurvesData.ExtraDataEntry("Effect [E]", Objects.toString(effect), 0xff5599f0));
                }
            }
        }

        if (!entry.hasExecutedFirstEffect)
        {
            double expectedTime = entry.stepper.timeline().getTimeForIndex(0);
            if (time > expectedTime)
            {
                T effect = entry.stepper.timeline().getEntryForIndex(0);
                callback.accept(effect);
                if (CurveDebug.ENABLE_CURVE_DEBUG)
                {
                    CurveDebug.addMajorToNextPoint(new CurvesData.ExtraDataEntry("Effect [S]", Objects.toString(effect), 0xff5599f0));
                }
                entry.hasExecutedFirstEffect = true;
            }
            return;
        }

        int lastIndex = entry.stepper.getLastIndex();
        int entryForTime = entry.stepper.getEntryForTime(direction, time);

        if (lastIndex != entryForTime)
        {
            T effect = entry.stepper.timeline().getEntryForIndex(entryForTime);
            callback.accept(effect);
            if (CurveDebug.ENABLE_CURVE_DEBUG)
            {
                CurveDebug.addMajorToNextPoint(new CurvesData.ExtraDataEntry("Effect [N]", Objects.toString(effect), 0xff5599f0));
            }
        }
    }

    private @Nullable Vector3f tickStepper(UUID uuid, OrlangEnvironment environment, @Nullable TimelineStepper<? extends EitherOrVec3Keyframe> stepper, String debugName)
    {
        if (stepper == null)
            return null;

        int entryForTime = stepper.getEntryForTime(direction, time);

        double currentTime = stepper.timeline().getTimeForIndex(entryForTime);
        double nextTime = stepper.timeline().getTimeForIndex(entryForTime + 1);
        double ticks = currentTime != nextTime ? Math.clamp(((time - currentTime) / (nextTime - currentTime)), 0, 1) : Interpolator.NO_NEXT_FRAME;

        if (CurveDebug.ENABLE_CURVE_DEBUG)
        {
            CurveDebug.setPart(uuid, debugName);
            if (CurveDebug.get3d(uuid, debugName).lastEntryForTime != entryForTime)
            {
                CurveDebug.get3d(uuid, debugName).lastEntryForTime = entryForTime;
                CurveDebug.addMajorToNextPoint(new CurvesData.ExtraDataEntry("Entry for time: ", "" + entryForTime, 0));
            }
            CurveDebug.addMinorToNextPoint(new CurvesData.ExtraDataEntry("ticks: ", "%.6f".formatted(ticks), 0));
            CurveDebug.addMinorToNextPoint(new CurvesData.ExtraDataEntry("currentTime: ", "%.6f".formatted(currentTime), 0));
            CurveDebug.addMinorToNextPoint(new CurvesData.ExtraDataEntry("nextTime: ", "%.6f".formatted(nextTime), 0));
        }

        return Interpolator.applyFrames(stepper, ticks, entryForTime, environment, time >= currentTime ? FrameSide.AFTER : FrameSide.BEFORE);
    }

    /// Can mutate matricies in [AnimationTicker#resultingMatricies]!
    public Matrix4f[] createMatricies()
    {
        Matrix4f[] array = new Matrix4f[model.value().bones().size()];

        for (ModelBone bone : model.value().bones())
        {
            Matrix4f local = resultingMatricies[bone.index()];

            if (bone.parent() >= 0)
            {
                Matrix4f parent = array[bone.parent()];
                parent = parent == null ? new Matrix4f() : parent;
                array[bone.index()] = new Matrix4f(parent).mul(local);
            } else
            {
                array[bone.index()] = local;
            }
        }

        return array;
    }

    public void reset()
    {
        for (ElementSteppers ticker : steppers)
        {
            ticker.reset(direction);
        }
        if (effectSteppers != null)
            effectSteppers.reset(direction);
        finished = false;
        time = 0;
    }
}
