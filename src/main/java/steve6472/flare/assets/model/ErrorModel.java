package steve6472.flare.assets.model;

import org.joml.Vector3f;
import steve6472.core.registry.Key;
import steve6472.flare.FlareConstants;
import steve6472.flare.assets.model.element.impl.CubeElement;
import steve6472.flare.assets.model.element.impl.CubeFace;
import steve6472.flare.assets.model.element.impl.FaceType;
import steve6472.flare.assets.model.element.impl.MutableUVRect;

import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Created by steve6472
 * Date: 9/25/2024
 * Project: Flare <br>
 */
public final class ErrorModel
{
    private ErrorModel() {}

    @Deprecated(forRemoval = true)
    public static final String VERSION = "null";

    public static final Key KEY = Key.withNamespace(FlareConstants.NAMESPACE, "error_model");

    public static final LoadedModel INSTANCE = new LoadedModel(
        List.of(new CubeElement(
            UUID.randomUUID(),
            new Vector3f(-0.5f, -0.5f, -0.5f),
            new Vector3f(0.5f, 0.5f, 0.5f),
            0f,
            new Vector3f(),
            new Vector3f(),
            new EnumMap<>(
                Map.of(
                    FaceType.NORTH, makeFace(),
                    FaceType.EAST, makeFace(),
                    FaceType.SOUTH, makeFace(),
                    FaceType.WEST, makeFace(),
                    FaceType.UP, makeFace(),
                    FaceType.DOWN, makeFace()
                )
            )
        ))
    );

    private static CubeFace makeFace()
    {
        return new CubeFace(new MutableUVRect(0, 0, 1, 1), FlareConstants.ERROR_TEXTURE);
    }

    /// Buffer is filled from [BlockbenchLoader]
    public static final Model VK_INSTANCE = new ModelImpl();

    public static final BufferedImage IMAGE = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);

    static
    {
        IMAGE.setRGB(0, 0, 0xff000000);
        IMAGE.setRGB(1, 0, 0xffff00ff);
        IMAGE.setRGB(1, 1, 0xff000000);
        IMAGE.setRGB(0, 1, 0xffff00ff);
    }
}
