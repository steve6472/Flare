package steve6472.flare.assets.model;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/// Created by steve6472
/// Date: 12/17/2026
/// Project: Flare
///
/// @param velocity may be null, depends on [steve6472.flare.assets.model.animation.ModelAnimator#setCalculateLocatorVelocity(boolean)] setting
public record AnimatedLocatorInfo(String name, Vector3f position, @Nullable Vector3f velocity)
{
}
