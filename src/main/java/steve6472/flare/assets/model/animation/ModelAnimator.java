package steve6472.flare.assets.model.animation;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import steve6472.core.registry.Holder;
import steve6472.core.registry.Key;
import steve6472.flare.assets.model.*;
import steve6472.flare.assets.model.animation.controller.LoadedController;
import steve6472.flare.assets.model.animation.controller.ModelController;
import steve6472.flare.registry.BuiltInFlareRegistries;
import steve6472.flare.render.Reloadable;
import steve6472.flare.tracy.FlareProfiler;
import steve6472.flare.tracy.Profiler;
import steve6472.orlang.OrlangEnvironment;

import java.util.*;

/**
 * Created by steve6472
 * Date: 11/27/2026
 * Project: Flare <br>
 *
 */
public class ModelAnimator implements Reloadable
{
    private final Holder<Model> model;
    private final Holder<LoadedModel> loadedModel;
    private final Map<String, ModelController> controllers;
    private final Map<String, AnimatedLocatorInfo> locators;
    private Matrix4f[] resultingMatricies;
    private OrlangEnvironment environment;
    /// Toggles whether velocity is calculated for Locators
    private boolean calculateLocatorVelocity;

    // This gets passed down to AnimationTicker and the callbacks are called from there
    // It avoids having to pass down whole ModelAnimator
    private final EffectCallbackRunner effectCallbacks;
    public final Matrix4f modelTransform;

    /// Object to hold any user data (for example an entity reference)
    /// This is also passed for effect callbacks for convenience
    public Object userData;

    public ModelAnimator(Key model, OrlangEnvironment environment, EffectCallbacks callbacks)
    {
        this.model = BuiltInFlareRegistries.MODEL.get(model).orElseThrow(() -> new NoSuchElementException("No model found for key '" + model + "'"));
        this.loadedModel = BuiltInFlareRegistries.LOADED_MODEL.get(model).orElseThrow();
        this.modelTransform = new Matrix4f();
        this.controllers = new HashMap<>();
        this.locators = new HashMap<>();
        this.environment = environment;
        this.effectCallbacks = new EffectCallbackRunner();
        this.effectCallbacks.modelAnimator = this;
        if (callbacks != null)
            setCallbacks(callbacks);
        reload();
    }

    public ModelAnimator(Key model, OrlangEnvironment environment)
    {
        this(model, environment, null);
    }

    public void setCallbacks(EffectCallbacks callbacks)
    {
        this.effectCallbacks.sound = callbacks.sound;
        this.effectCallbacks.particle = callbacks.particle;
    }

    public void setUserData(Object userData)
    {
        this.userData = userData;
        this.effectCallbacks.userData = userData;
    }

    public void setEnvironment(OrlangEnvironment environment)
    {
        this.environment = environment;
    }

    public void setCalculateLocatorVelocity(boolean enabled)
    {
        this.calculateLocatorVelocity = enabled;
    }

    public void forceState(String controller, String state)
    {
        ModelController modelController = controllers.get(controller);
        if (modelController == null)
            return;
        modelController.forceTransition(state, environment);
    }

    public void tick(OrlangEnvironment environment, float frameTime)
    {
        Profiler profiler = FlareProfiler.frame();
        profiler.push("ModelAnimator");

        profiler.push("identity");
        for (Matrix4f resultingMatrix : resultingMatricies)
            resultingMatrix.identity();

        profiler.popPush("ModelControllers");
        for (ModelController controller : controllers.values())
        {
            controller.tickFrame(environment, frameTime);
            Matrix4f[] tickerTransformations = controller.getTransformations();

            profiler.push("multResult");
            for (int i = 0; i < resultingMatricies.length; i++)
            {
                resultingMatricies[i].mul(tickerTransformations[i]);
            }
            profiler.pop();
        }

        profiler.popPush("Multiply with ModelTransform");
        for (Matrix4f matrix4f : resultingMatricies)
        {
            matrix4f.mulLocal(modelTransform);
        }

        profiler.popPush("tickLocators");
        tickLocators();
        profiler.pop();
        profiler.pop();
    }

    private void tickLocators()
    {
        Collection<BasicLocatorInfo> modelLocators = model.value().locators();
        for (BasicLocatorInfo modelLocator : modelLocators)
        {
            if (calculateLocatorVelocity)
            {
                tickLocatorVelocity(modelLocator);
            } else
            {
                tickLocator(modelLocator);
            }
        }
    }

    private void tickLocator(BasicLocatorInfo modelLocator)
    {
        Vector3f position = new Vector3f(modelLocator.position());
        position.mulPosition(modelLocator.transformIndex() == BasicLocatorInfo.NOT_ANIMATED_INDEX ? modelTransform : resultingMatricies[modelLocator.transformIndex()]);
        locators.put(modelLocator.name(), new AnimatedLocatorInfo(modelLocator.name(), position, null));
    }

    private void tickLocatorVelocity(BasicLocatorInfo modelLocator)
    {
        if (modelLocator.transformIndex() == BasicLocatorInfo.NOT_ANIMATED_INDEX)
        {
            Vector3f position = new Vector3f(modelLocator.position());
            position.mulPosition(modelTransform);
            locators.put(modelLocator.name(), new AnimatedLocatorInfo(modelLocator.name(), position, new Vector3f()));
            return;
        }

        Vector3f position = new Vector3f(modelLocator.position());
        position.mulPosition(resultingMatricies[modelLocator.transformIndex()]);

        AnimatedLocatorInfo previousFrame = locators.get(modelLocator.name());
        Vector3f velocity = new Vector3f();
        if (previousFrame != null)
            velocity.set(position).sub(previousFrame.position());

        locators.put(modelLocator.name(), new AnimatedLocatorInfo(modelLocator.name(), position, velocity));
    }

    /// Returns world-space location.
    /// Velocity is in model space (I think) (if it even works at all).
    public Optional<AnimatedLocatorInfo> getLocator(String name)
    {
        return Optional.ofNullable(locators.get(name));
    }

    public Map<String, AnimatedLocatorInfo> getLocators()
    {
        return locators;
    }

    public Matrix4f[] getTransformations()
    {
        return resultingMatricies;
    }

    // reloading modules
    public void reload()
    {
        controllers.clear();
        locators.clear();

        Map<String, LoadedController> loadedControllers = loadedModel.value().controllers();
        loadedControllers.forEach((name, loadedController) ->
            controllers.put(name, new ModelController(this.effectCallbacks, this.loadedModel, this.model, loadedController, environment))
        );

        resultingMatricies = new Matrix4f[this.model.value().bones().size()];
        for (ModelBone bone : this.model.value().bones())
        {
            resultingMatricies[bone.index()] = new Matrix4f();
        }

        Collection<BasicLocatorInfo> modelLocators = model.value().locators();
        for (BasicLocatorInfo modelLocator : modelLocators)
        {
            locators.put(modelLocator.name(), new AnimatedLocatorInfo(modelLocator.name(), new Vector3f(modelLocator.position()), new Vector3f()));
        }

        // per each controller (map by controller name) store last state (state name)
        // rebuild state machines
        // try to find last state as per map in step 1
        // if no state is found then: select initial_state and try to run any transitions until we stop
    }
}
