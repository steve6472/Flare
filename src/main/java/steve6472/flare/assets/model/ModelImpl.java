package steve6472.flare.assets.model;

import java.util.*;

/**
 * Created by steve6472
 * Date: 9/16/2026
 * Project: Flare <br>
 *
 */
public class ModelImpl implements Model
{
    public VkModel modelStatic;
    public VkModel modelAnimated;
    public VkModel modelArmature;

    /// Immutable lists
    public Collection<ModelBone> bones;
    public Collection<BasicLocatorInfo> locators;

    public ModelImpl()
    {
    }

    @Override
    public ModelBone getBone(UUID uuid)
    {
        return bones.stream().filter(b -> b.uuid().equals(uuid)).findFirst().orElseThrow(() -> new NoSuchElementException("Element " + uuid + " not found"));
    }

    @Override
    public Collection<ModelBone> bones()
    {
        return bones;
    }

    @Override
    public Collection<BasicLocatorInfo> locators()
    {
        return locators;
    }

    @Override
    public Optional<VkModel> asStatic()
    {
        return Optional.ofNullable(modelStatic);
    }

    @Override
    public Optional<VkModel> asAnimated()
    {
        return Optional.ofNullable(modelAnimated);
    }

    @Override
    public Optional<VkModel> asArmature()
    {
        return Optional.ofNullable(modelArmature);
    }

    @Override
    public void destroy()
    {
        asStatic().ifPresent(VkModel::destroy);
        asAnimated().ifPresent(VkModel::destroy);
        asArmature().ifPresent(VkModel::destroy);
        modelStatic = null;
        modelAnimated = null;
        modelArmature = null;
    }
}
