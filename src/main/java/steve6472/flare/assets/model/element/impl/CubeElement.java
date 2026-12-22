package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Vector2f;
import org.joml.Vector3f;
import steve6472.core.registry.StringValue;
import steve6472.core.util.ExtraCodecs;
import steve6472.flare.assets.atlas.Atlas;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.GeometryElement;
import steve6472.flare.ui.textures.SpriteEntry;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

/**
 * Created by steve6472
 * Date: 7/18/2026
 * Project: Flare <br>
 *
 */
public record CubeElement(UUID uuid, Vector3f from, Vector3f to, float inflate, Vector3f origin, Vector3f rotation, EnumMap<FaceType, CubeFace> faces) implements GeometryElement
{
    public static final MapCodec<CubeElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.UUID.fieldOf("uuid").forGetter(CubeElement::uuid),
        ExtraCodecs.VEC_3F.fieldOf("from").forGetter(CubeElement::from),
        ExtraCodecs.VEC_3F.fieldOf("to").forGetter(CubeElement::to),
        Codec.FLOAT.fieldOf("inflate").forGetter(CubeElement::inflate),
        ExtraCodecs.VEC_3F.fieldOf("origin").forGetter(CubeElement::origin),
        ExtraCodecs.VEC_3F.fieldOf("rotation").forGetter(CubeElement::rotation),
        StringValue.mapCodec(FaceType.class, CubeFace.CODEC).fieldOf("faces").forGetter(CubeElement::faces)
    ).apply(instance, CubeElement::new));

    @Override
    public void fixUvs(Atlas atlas)
    {
        faces.forEach((_, face) -> {
            SpriteEntry sprite = atlas.getSprite(face.texture());
            face.uv().fix(sprite.uv());
        });
    }

    @Override
    public List<Vector3f> toVertices() {
        List<Vector3f> vertices = new ArrayList<>(6 * faces.size());

        // Define the 8 vertices of the cuboid using 'from' and 'to'

        Vector3f v111 = new Vector3f(from).add(-inflate, -inflate, -inflate);
        Vector3f v110 = new Vector3f(from.x, from.y, to.z).add(-inflate, -inflate, inflate);
        Vector3f v101 = new Vector3f(from.x, to.y, from.z).add(-inflate, inflate, -inflate);
        Vector3f v100 = new Vector3f(from.x, to.y, to.z).add(-inflate, inflate, inflate);
        Vector3f v011 = new Vector3f(to.x, from.y, from.z).add(inflate, -inflate, -inflate);
        Vector3f v010 = new Vector3f(to.x, from.y, to.z).add(inflate, -inflate, inflate);
        Vector3f v001 = new Vector3f(to.x, to.y, from.z).add(inflate, inflate, -inflate);
        Vector3f v000 = new Vector3f(to.x, to.y, to.z).add(inflate, inflate, inflate);

        // Add vertices for each face if it exists
        if (faces.containsKey(FaceType.NORTH))
        {
            vertices.add(new Vector3f(v001));
            vertices.add(new Vector3f(v011));
            vertices.add(new Vector3f(v111));
            vertices.add(new Vector3f(v111));
            vertices.add(new Vector3f(v101));
            vertices.add(new Vector3f(v001));
        }

        if (faces.containsKey(FaceType.EAST))
        {
            vertices.add(new Vector3f(v000));
            vertices.add(new Vector3f(v010));
            vertices.add(new Vector3f(v011));
            vertices.add(new Vector3f(v011));
            vertices.add(new Vector3f(v001));
            vertices.add(new Vector3f(v000));
        }

        if (faces.containsKey(FaceType.SOUTH))
        {
            vertices.add(new Vector3f(v100));
            vertices.add(new Vector3f(v110));
            vertices.add(new Vector3f(v010));
            vertices.add(new Vector3f(v010));
            vertices.add(new Vector3f(v000));
            vertices.add(new Vector3f(v100));
        }

        if (faces.containsKey(FaceType.WEST))
        {
            vertices.add(new Vector3f(v101));
            vertices.add(new Vector3f(v111));
            vertices.add(new Vector3f(v110));
            vertices.add(new Vector3f(v110));
            vertices.add(new Vector3f(v100));
            vertices.add(new Vector3f(v101));
        }

        if (faces.containsKey(FaceType.UP))
        {
            vertices.add(new Vector3f(v101));
            vertices.add(new Vector3f(v100));
            vertices.add(new Vector3f(v000));
            vertices.add(new Vector3f(v000));
            vertices.add(new Vector3f(v001));
            vertices.add(new Vector3f(v101));
        }

        if (faces.containsKey(FaceType.DOWN))
        {
            vertices.add(new Vector3f(v110));
            vertices.add(new Vector3f(v111));
            vertices.add(new Vector3f(v011));
            vertices.add(new Vector3f(v011));
            vertices.add(new Vector3f(v010));
            vertices.add(new Vector3f(v110));
        }

        return vertices;
    }

    @Override
    public List<Vector3f> toNormals()
    {
        List<Vector3f> normals = new ArrayList<>(6 * faces.size());
        if (faces.containsKey(FaceType.NORTH)) addNormalForFace(normals, new Vector3f(0, 0, -1));
        if (faces.containsKey(FaceType.EAST)) addNormalForFace(normals, new Vector3f(1, 0, 0));
        if (faces.containsKey(FaceType.SOUTH)) addNormalForFace(normals, new Vector3f(0, 0, 1));
        if (faces.containsKey(FaceType.WEST)) addNormalForFace(normals, new Vector3f(-1, 0, 0));
        if (faces.containsKey(FaceType.UP)) addNormalForFace(normals, new Vector3f(0, 1, 0));
        if (faces.containsKey(FaceType.DOWN)) addNormalForFace(normals, new Vector3f(0, -1, 0));
        return normals;
    }

    private void addNormalForFace(List<Vector3f> normals, Vector3f normal)
    {
        for (int i = 0; i < 6; i++)
        {
            normals.add(normal);
        }
    }

    @Override
    public List<Vector2f> toUVs()
    {
        List<Vector2f> uvCoords = new ArrayList<>(6 * faces.size());

        for (FaceType face : FaceType.values())
        {
            if (faces.containsKey(face))
            {
                MutableUVRect uv = faces.get(face).uv();
                Vector2f tl = new Vector2f(uv.x(), uv.y());
                Vector2f br = new Vector2f(uv.z(), uv.w());

                uvCoords.add(new Vector2f(tl.x, tl.y));
                uvCoords.add(new Vector2f(tl.x, br.y));
                uvCoords.add(new Vector2f(br.x, br.y));
                uvCoords.add(new Vector2f(br.x, br.y));
                uvCoords.add(new Vector2f(br.x, tl.y));
                uvCoords.add(new Vector2f(tl.x, tl.y));
            }
        }

        return uvCoords;
    }

    @Override
    public MapCodec<? extends Element> codec()
    {
        return CODEC;
    }
}
