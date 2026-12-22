package steve6472.test;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import steve6472.core.registry.Holder;
import steve6472.core.registry.Key;
import steve6472.flare.*;
import steve6472.flare.assets.model.Model;
import steve6472.flare.assets.model.animation.*;
import steve6472.flare.assets.model.animation.controller.AnimationQuery;
import steve6472.flare.core.FrameInfo;
import steve6472.flare.pipeline.builder.PipelineConstructor;
import steve6472.flare.registry.BuiltInFlareRegistries;
import steve6472.flare.render.Reloadable;
import steve6472.flare.render.common.CommonBuilder;
import steve6472.flare.render.common.CommonRenderSystem;
import steve6472.flare.render.common.FlightFrame;
import steve6472.flare.render.debug.DebugRender;
import steve6472.flare.struct.Struct;
import steve6472.flare.struct.def.Push;
import steve6472.flare.struct.def.SBO;
import steve6472.flare.tracy.FlareProfiler;
import steve6472.flare.tracy.Profiler;
import steve6472.orlang.*;

import java.util.List;

import static org.lwjgl.vulkan.VK10.*;

/**
 * Created by steve6472
 * Date: 8/31/2024
 * Project: Flare <br>
 */
public class AnimatedGroupRenderSystem extends CommonRenderSystem implements Reloadable
{
    Holder<Model> model3d;

    ModelAnimator modelAnimator;
    OrlangEnvironment environment;

    static final Key MODEL_KEY = TestApp.workshopKey("dead_traveler_skeleton");

    static final AST.Node.Identifier GROUND_SPEED = new AST.Node.Identifier(VarContext.VARIABLE, "ground_speed");
    static final AST.Node.Identifier SLASH = new AST.Node.Identifier(VarContext.VARIABLE, "slash");
    public boolean flag = false;

    private static final EffectCallbacks PRINT_EFFECTS = new EffectCallbacks()
        .setSound((_, _, frame) -> System.out.println(frame))
        .setParticle((_, _, frame) -> System.out.println(frame));

    public AnimatedGroupRenderSystem(MasterRenderer masterRenderer, PipelineConstructor pipeline)
    {
        super(masterRenderer, pipeline, CommonBuilder.create()
            .entrySBO(SBO.BONES.sizeof(), VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT, VK_SHADER_STAGE_VERTEX_BIT)
            .entryImage(BuiltInFlareRegistries.ATLAS.get(FlareConstants.ATLAS_BLOCKBENCH).orElseThrow().value().getSampler()));

        environment = new OrlangEnvironment();
        environment.queryFunctionSet = new AnimQuery();
        modelAnimator = new ModelAnimator(MODEL_KEY, environment, PRINT_EFFECTS);

        model3d = BuiltInFlareRegistries.MODEL.get(MODEL_KEY).orElseThrow();
    }

    @Override
    public void reload()
    {
        super.reload();
        modelAnimator.reload();
    }

    // TODO: instead of nextTime and lastTime make just "time" method and pass in the direction of timelineTicker (add the direction there)
    // TODO: this will possibly require a constant to multiply the result by 1/16

    @Override
    protected void render(FlightFrame flightFrame, FrameInfo frameInfo, MemoryStack stack)
    {
        environment.setValue(SLASH, OrlangValue.FALSE);

        if (TestKeybinds.V.isActive())
        {
            flag = !flag;
        }
        environment.setValue(GROUND_SPEED, flag ? OrlangValue.num(1) : OrlangValue.num(0));

        if (TestKeybinds.G.isActive())
        {
            environment.setValue(SLASH, OrlangValue.TRUE);
        }

        // Update

        Matrix4f modelTransform = new Matrix4f();
//        modelTransform.translate((float) Math.sin(Math.toRadians((System.currentTimeMillis() % 3600)) / 10f), 0, -1);

        Profiler profiler = FlareProfiler.frame();
        profiler.push("animate");
        modelAnimator.modelTransform.set(modelTransform);
        modelAnimator.tick(environment, frameInfo.frameTime());

        modelAnimator.getLocators().forEach((_, info) -> {
            DebugRender.addDebugObjectForFrame(DebugRender.lineCube(info.position(), 0.05f, DebugRender.CYAN));
            if (info.velocity() != null)
                DebugRender.addDebugObjectForFrame(DebugRender.line(info.position(), new Vector3f(info.velocity()).add(info.position()), DebugRender.RED));
        });

        Matrix4f[] array = modelAnimator.getTransformations();
        profiler.pop();

        var sbo = SBO.BONES.create((Object) array);

        flightFrame.getBuffer(0).writeToBuffer(SBO.BONES::memcpy, List.of(sbo), array.length * 64L, 0);
        flightFrame.getBuffer(0).flush(array.length * 64L, 0);

        Struct struct = Push.SKIN.create(array.length, 0);
        Push.SKIN.push(struct, frameInfo.commandBuffer(), pipeline().pipelineLayout(), VK_SHADER_STAGE_VERTEX_BIT, 0);

        model3d.value().asAnimated().orElseThrow().bind(frameInfo.commandBuffer());
        model3d.value().asAnimated().orElseThrow().draw(frameInfo.commandBuffer());
    }

    @Override
    protected void updateData(FlightFrame flightFrame, FrameInfo frameInfo)
    {
    }

    public static final class AnimQuery extends QueryFunctionSet implements AnimationQuery
    {
        private double animTime;
        private boolean anyAnimFinished, allAnimsFinished;

        public AnimQuery()
        {
            functions.put(FlareConstants.Model.Q_ANIM_TIME, OrlangValue.func(() -> animTime));
            functions.put(FlareConstants.Model.Q_ANY_ANIMATIONS_FINISHED, OrlangValue.func(() -> anyAnimFinished));
            functions.put(FlareConstants.Model.Q_ALL_ANIMATIONS_FINISHED, OrlangValue.func(() -> allAnimsFinished));
        }

        @Override
        public void setAnimTime(double animTime)
        {
            this.animTime = animTime;
        }

        @Override
        public void setAnyAnimationFinished(boolean flag)
        {
            anyAnimFinished = flag;
        }

        @Override
        public void setAllAnimationsFinished(boolean flag)
        {
            allAnimsFinished = flag;
        }
    }
}
