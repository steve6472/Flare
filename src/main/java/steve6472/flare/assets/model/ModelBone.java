package steve6472.flare.assets.model;

import org.joml.Vector3f;

import java.util.UUID;

/**
 * Created by steve6472
 * Date: 11/17/2026
 * Project: Flare <br>
 *
 */
public interface ModelBone
{
    UUID uuid();
    int index();
    int parent();
    Vector3f pivot();
}
