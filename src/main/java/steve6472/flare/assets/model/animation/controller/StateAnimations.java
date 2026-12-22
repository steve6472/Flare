package steve6472.flare.assets.model.animation.controller;

import org.joml.Matrix4f;
import steve6472.core.registry.Holder;
import steve6472.flare.assets.model.LoadedModel;
import steve6472.flare.assets.model.Model;
import steve6472.flare.assets.model.ModelBone;
import steve6472.flare.assets.model.animation.AnimationTicker;
import steve6472.flare.assets.model.animation.EffectCallbackRunner;
import steve6472.flare.tracy.FlareProfiler;
import steve6472.flare.tracy.Profiler;
import steve6472.orlang.OrlangEnvironment;
import steve6472.orlang.codec.OrBoolValue;

import java.util.List;

/**
 * Created by steve6472
 * Date: 11/27/2026
 * Project: Flare <br>
 *
 */
public class StateAnimations
{
    private final ConditionAnimationTicker[] tickers;
    private final Matrix4f[] resultingMatricies;

    boolean allAnimationsFinished;
    boolean anyAnimationFinished;

    public StateAnimations(EffectCallbackRunner callbacks, Holder<LoadedModel> loadedModel, Holder<Model> model, State state)
    {
        List<TargetAnimation> stateAnimations = state.animations();
        tickers = new ConditionAnimationTicker[stateAnimations.size()];

        for (int i = 0; i < stateAnimations.size(); i++)
        {
            AnimationTicker ticker = new AnimationTicker(callbacks, model, loadedModel.value().getAnimation(stateAnimations.get(i).animationName()));
            tickers[i] = new ConditionAnimationTicker(ticker, stateAnimations.get(i).condition());
        }

        resultingMatricies = new Matrix4f[model.value().bones().size()];
        for (ModelBone bone : model.value().bones())
        {
            resultingMatricies[bone.index()] = new Matrix4f();
        }
    }

    public void start(OrlangEnvironment environment)
    {
        allAnimationsFinished = false;
        anyAnimationFinished = false;

        for (ConditionAnimationTicker ticker : tickers)
        {
            ticker.start(environment);
        }
    }

    public void tick(OrlangEnvironment environment, float frameTime)
    {
        if (tickers.length == 0)
            return;

        Profiler profiler = FlareProfiler.frame();

        profiler.push("tick");
        for (Matrix4f resultingMatrix : resultingMatricies)
            resultingMatrix.identity();

        allAnimationsFinished = true;
        anyAnimationFinished = false;

        for (ConditionAnimationTicker ticker : tickers)
        {
            if (!ticker.isTicking)
                continue;

            profiler.push("AnimationTicker");

            ticker.ticker.tickFrame(environment, frameTime);
            Matrix4f[] tickerTransformations = ticker.ticker.createMatricies();

            profiler.popPush("mult");
            for (int i = 0; i < resultingMatricies.length; i++)
            {
                resultingMatricies[i].mul(tickerTransformations[i]);
            }

            allAnimationsFinished = ticker.hasFinishedAtLeastOnce() && allAnimationsFinished;
            anyAnimationFinished = ticker.hasFinishedAtLeastOnce() || anyAnimationFinished;
            profiler.pop();
        }
        profiler.pop();
    }

    public Matrix4f[] getTransformations()
    {
        return resultingMatricies;
    }

    private static class ConditionAnimationTicker
    {
        private final AnimationTicker ticker;
        private final OrBoolValue condition;
        private boolean isTicking;
        private boolean hasFinishedAtLeastOnce;

        public ConditionAnimationTicker(AnimationTicker ticker, OrBoolValue condition)
        {
            this.ticker = ticker;
            this.condition = condition;
            this.isTicking = false;
            this.hasFinishedAtLeastOnce = false;

            Runnable finishedAtLeastOnce = () -> this.hasFinishedAtLeastOnce = true;
            ticker.loopRestartCallback = finishedAtLeastOnce;
            ticker.endHoldCallback = finishedAtLeastOnce;
            ticker.endOnceCallback = finishedAtLeastOnce;
        }

        public void start(OrlangEnvironment environment)
        {
            isTicking = condition.evaluateAndGet(environment);
            if (isTicking)
            {
                ticker.reset();
                hasFinishedAtLeastOnce = false;
            }
        }

        public boolean hasFinishedAtLeastOnce()
        {
            return hasFinishedAtLeastOnce;
        }
    }
}
