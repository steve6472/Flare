package steve6472.flare.assets.model;

import steve6472.core.log.Log;
import steve6472.core.registry.Registry;
import steve6472.flare.FlareParts;
import steve6472.flare.assets.atlas.Atlas;
import steve6472.flare.assets.model.primitive.*;
import steve6472.flare.core.Flare;
import steve6472.flare.registry.BuiltInFlareRegistries;
import steve6472.flare.registry.VkSetup;
import steve6472.flare.tracy.FlareProfiler;
import steve6472.flare.tracy.Profiler;

import java.util.logging.Logger;

/**
 * Created by steve6472
 * Date: 9/22/2024
 * Project: Flare <br>
 */
public class BlockbenchLoader
{
    private static final Logger LOGGER = Log.getLogger(BlockbenchLoader.class);

    public static void fixModelUvs(Atlas atlas)
    {
        BuiltInFlareRegistries.LOADED_MODEL.listElements().forEach(ref -> {
            LoadedModel model = ref.value();
            model.fixUvs(atlas);
        });

        ErrorModel.INSTANCE.fixUvs(atlas);
    }

    public static void loadModels(Registry<LoadedModel> registry)
    {
        Profiler profiler = FlareProfiler.frame();
        profiler.push("loadModels");
        Flare.getModuleManager().loadModuleJsonCodecs(
            FlareParts.MODEL,
            LoadedModel.CODEC,
            (_, _, key, loadedModel) -> Registry.register(registry, key, loadedModel),
            (ex, key) -> Log.exception(LOGGER, ex, "Failed to load Model '" + key + "'")
        );
        profiler.pop();
    }

    public static void createModels(Registry<Model> registry, VkSetup setup)
    {
        Profiler frame = FlareProfiler.frame();
        frame.push("createModels");
        if (ErrorModel.VK_INSTANCE.asStatic().isEmpty())
        {
            PrimitiveCreator.makeErrorModel(setup);
        }
        Registry.register(registry, ErrorModel.KEY, ErrorModel.VK_INSTANCE);

        BuiltInFlareRegistries.LOADED_MODEL.listElements().forEach(ref -> {
            LOGGER.finest("Creating model '" + ref.key().resource() + "'");
            LoadedModel loadedModel = ref.value();
            Model model = PrimitiveCreator.makeModel(loadedModel, setup);
            Registry.register(registry, ref.key().resource(), model);
        });
        frame.pop();
    }
}
