package steve6472.flare.assets.model.animation.controller;

import org.joml.Matrix4f;
import steve6472.core.registry.Holder;
import steve6472.flare.assets.model.LoadedModel;
import steve6472.flare.assets.model.Model;
import steve6472.flare.assets.model.ModelBone;
import steve6472.flare.assets.model.animation.EffectCallbackRunner;
import steve6472.flare.tracy.FlareProfiler;
import steve6472.flare.tracy.Profiler;
import steve6472.orlang.OrlangEnvironment;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Created by steve6472
 * Date: 12/14/2026
 * Project: Flare <br>
 *
 */
public class ModelController
{
    private final Map<String, State> states;
    private final Map<String, StateAnimations> animationsStorage;
    private final Matrix4f[] resultingMatricies;

    private State currentState;
    private StateAnimations currentStateAnimations;
    private StateAnimations previousStateAnimations;

    private float blendTarget;
    private float blendTime;

    public ModelController(EffectCallbackRunner callbacks, Holder<LoadedModel> loadedModel, Holder<Model> model, LoadedController controller, OrlangEnvironment environment)
    {
        states = Map.copyOf(controller.states());

        animationsStorage = new HashMap<>();
        states.forEach((name, state) -> animationsStorage.put(name, new StateAnimations(callbacks, loadedModel, model, state)));

        resultingMatricies = new Matrix4f[model.value().bones().size()];
        for (ModelBone bone : model.value().bones())
        {
            resultingMatricies[bone.index()] = new Matrix4f();
        }

        currentStateAnimations = animationsStorage.get(controller.initialState());
        currentState = states.get(controller.initialState());
        currentStateAnimations.start(environment);
    }

    public void tickFrame(OrlangEnvironment environment, float frameTime)
    {
        Profiler profiler = FlareProfiler.frame();
        profiler.push("tick");

        profiler.push("misc");
        handleBlend(frameTime);
        attemptTransition(environment);
        profiler.pop();

        profiler.push("tick current");
        currentStateAnimations.tick(environment, frameTime);
        Matrix4f[] currentTransformations = currentStateAnimations.getTransformations();
        for (int i = 0; i < currentTransformations.length; i++)
        {
            resultingMatricies[i].set(currentTransformations[i]);
        }
        profiler.pop();

        if (environment.queryFunctionSet instanceof AnimationQuery animationQuery)
        {
            animationQuery.setAllAnimationsFinished(currentStateAnimations.allAnimationsFinished);
            animationQuery.setAnyAnimationFinished(currentStateAnimations.anyAnimationFinished);
        }

        if (blendTime > 0)
        {
            profiler.push("tick previous for blend");
            float blendFactor = getBlendFactor();
            previousStateAnimations.tick(environment, frameTime);
            Matrix4f[] previousTranformations = previousStateAnimations.getTransformations();
            for (int i = 0; i < previousTranformations.length; i++)
            {
                resultingMatricies[i].lerp(previousTranformations[i], blendFactor);
            }
            profiler.pop();
        }

        profiler.pop();
    }

    private void handleBlend(float frameTime)
    {
        if (blendTime > 0)
            blendTime -= frameTime;

        if (blendTime < 0)
            blendTime = 0;
    }

    private void attemptTransition(OrlangEnvironment environment)
    {
        Optional<String> nextStateOpt = currentState.getNextState(environment);
        nextStateOpt.ifPresent(newState -> forceTransition(newState, environment));
    }

    public void forceTransition(String newState, OrlangEnvironment environment)
    {
        blendTarget = currentState.blendTransitionSeconds();
        blendTime = blendTarget;

        if (environment.queryFunctionSet instanceof AnimationQuery animationQuery)
        {
            animationQuery.setAllAnimationsFinished(false);
            animationQuery.setAnyAnimationFinished(false);
        }

        currentState = states.get(newState);
        previousStateAnimations = currentStateAnimations;
        currentStateAnimations = animationsStorage.get(newState);
        currentStateAnimations.start(environment);
    }

    private float getBlendFactor()
    {
        return blendTime / blendTarget;
    }

    public Matrix4f[] getTransformations()
    {
        return resultingMatricies;
    }
}
