package steve6472.flare.assets.model.element;

import org.joml.Vector2f;
import org.joml.Vector3f;
import steve6472.flare.assets.atlas.Atlas;

import java.util.List;

/**
 * Created by steve6472
 * Date: 7/18/2026
 * Project: Flare <br>
 *
 */
public interface GeometryElement extends Element, TransformElement
{
    void fixUvs(Atlas atlas);

    List<Vector3f> toVertices();
    List<Vector3f> toNormals();
    List<Vector2f> toUVs();
}
