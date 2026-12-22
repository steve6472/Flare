package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Vector2f;
import org.joml.Vector3f;
import steve6472.core.util.ExtraCodecs;
import steve6472.flare.assets.atlas.Atlas;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.GeometryElement;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Created by steve6472
 * Date: 7/30/2026
 * Project: Flare <br>
 *
 */
public record MeshElement(UUID uuid, Vector3f origin, Vector3f rotation, List<MeshTri> triangles) implements GeometryElement
{
    public static final MapCodec<MeshElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.UUID.fieldOf("uuid").forGetter(MeshElement::uuid),
        ExtraCodecs.VEC_3F.fieldOf("origin").forGetter(MeshElement::origin),
        ExtraCodecs.VEC_3F.fieldOf("rotation").forGetter(MeshElement::rotation),
        MeshTri.CODEC.listOf().fieldOf("tris").forGetter(MeshElement::triangles)
    ).apply(instance, MeshElement::new));

    @Override
    public void fixUvs(Atlas atlas)
    {
        triangles.forEach(tri -> tri.fixUvs(atlas));
    }

    @Override
    public List<Vector3f> toVertices()
    {
        List<Vector3f> verticies = new ArrayList<>(triangles.size() * 3);
        for (MeshTri triangle : triangles)
        {
            for (int i = 0; i < 3; i++)
            {
                verticies.add(new Vector3f(triangle.vertices()[i]).add(origin));
            }
        }
        return verticies;
    }

    @Override
    public List<Vector3f> toNormals()
    {
        List<Vector3f> normals = new ArrayList<>(triangles.size() * 3);
        for (MeshTri triangle : triangles)
        {
            Vector3f normal = triangle.getNormal();
            for (int i = 0; i < 3; i++)
            {
                normals.add(normal);
            }
        }
        return normals;
    }

    @Override
    public List<Vector2f> toUVs()
    {
        List<Vector2f> uvs = new ArrayList<>(triangles.size() * 3);
        for (MeshTri triangle : triangles)
        {
            for (int i = 0; i < 3; i++)
            {
                uvs.add(new Vector2f(triangle.uv()[i].x(), triangle.uv()[i].y()));
            }
        }
        return uvs;
    }

    @Override
    public MapCodec<? extends Element> codec()
    {
        return CODEC;
    }
}
