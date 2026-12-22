package steve6472.flare.assets.model.element;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import steve6472.core.registry.Registry;
import steve6472.core.registry.Typed;
import steve6472.flare.assets.model.element.impl.*;
import steve6472.flare.registry.BuiltInFlareRegistries;

import java.util.UUID;
import java.util.function.Function;

/**
 * Created by steve6472
 * Date: 7/18/2026
 * Project: Flare <br>
 *
 */
public interface Element extends Typed<Element>
{
    Codec<Element> CODEC = BuiltInFlareRegistries.MODEL_ELEMENT.byKeyCodec().dispatch(Element::codec, Function.identity());

    static void bootstrap(Registry<MapCodec<? extends Element>> registry)
    {
        // Geometry elements
        Registry.register(registry, "cube", CubeElement.CODEC);
        Registry.register(registry, "mesh", MeshElement.CODEC);

        // Control elements
        Registry.register(registry, "group", GroupElement.CODEC);
        Registry.register(registry, "locator", LocatorElement.CODEC);
        Registry.register(registry, "null_object", NullObjectElement.CODEC);

        // Bounding Shapes
        Registry.register(registry, "bounding_box", BoundingBox.CODEC);
        Registry.register(registry, "bounding_sphere", BoundingSphere.CODEC);
        Registry.register(registry, "bounding_capsule", BoundingCapsule.CODEC);
    }

    UUID uuid();
}