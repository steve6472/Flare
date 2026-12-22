package steve6472.flare.assets.model;

import java.util.*;

/**
 * Created by steve6472
 * Date: 9/22/2024
 * Project: Flare <br>
 */
public interface Model
{
    ModelBone getBone(UUID uuid);
    Collection<ModelBone> bones();

    /// Returns locator information for the non-animated model
    Collection<BasicLocatorInfo> locators();

    Optional<VkModel> asStatic();
    Optional<VkModel> asAnimated();
    Optional<VkModel> asArmature();

    void destroy();

    // TODO: asStatic, asAnimated, asArmature (or something) instead of separate registries
    // asDefault should return best guess, if no animation is present return asStatic
    // If armature contains elements outside of the armature (normal cubes) calls to asArmature should return only the armature and asStatic should return only static parts
    // rendering should accept simply Model and try 3 pipelines
}
