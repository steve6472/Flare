package steve6472.flare.assets.model;

import org.joml.Vector3f;

import java.util.UUID;

/**
 * Created by steve6472
 * Date: 12/17/2026
 * Project: Flare <br>
 *
 */
public record BasicLocatorInfo(int transformIndex, UUID uuid, String name, Vector3f position)
{
    public static final int NOT_ANIMATED_INDEX = -1;
}
