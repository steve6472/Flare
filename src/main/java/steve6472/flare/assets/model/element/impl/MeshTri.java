package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.GeometryUtils;
import org.joml.Vector3f;
import steve6472.core.registry.Key;
import steve6472.core.util.ExtraCodecs;
import steve6472.flare.FlareConstants;
import steve6472.flare.assets.atlas.Atlas;
import steve6472.flare.ui.textures.SpriteEntry;

import java.util.List;
import java.util.Optional;

/**
 * Created by steve6472
 * Date: 7/30/2026
 * Project: Flare <br>
 *
 */
public record MeshTri(Vector3f[] vertices, MutableUV[] uv, Key texture)
{
    public static final Codec<MeshTri> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ExtraCodecs.VEC_3F.listOf(3, 3).fieldOf("vertices").forGetter(MeshTri::verticesToList),
        MutableUV.CODEC.listOf(3, 3).fieldOf("uvs").forGetter(MeshTri::uvToList),
        FlareConstants.FLARE_KEY_CODEC.optionalFieldOf("texture").forGetter(o -> Optional.of(o.texture))
    ).apply(instance, MeshTri::new));

    private MeshTri(List<Vector3f> vertices, List<MutableUV> uv, @SuppressWarnings("OptionalUsedAsFieldOrParameterType") Optional<Key> texture)
    {
        if (vertices.size() != 3) throw new RuntimeException("Incorrect count of vertices, expected 3, found " + vertices.size());
        if (uv.size() != 3) throw new RuntimeException("Incorrect count of uv, expected 3, found " + uv.size());
        this(vertices.toArray(new Vector3f[0]), uv.toArray(new MutableUV[0]), texture.orElse(FlareConstants.ERROR_TEXTURE));
    }

    private List<Vector3f> verticesToList()
    {
        return List.of(vertices);
    }

    private List<MutableUV> uvToList()
    {
        return List.of(uv);
    }

    public void fixUvs(Atlas atlas)
    {
        for (MutableUV uv : uv)
        {
            SpriteEntry sprite = atlas.getSprite(texture());
            uv.fix(sprite.uv());
        }
    }

    public Vector3f getNormal()
    {
        Vector3f normal = new Vector3f();
        GeometryUtils.normal(vertices[0], vertices[1], vertices[2], normal);
        return normal;
    }
}
