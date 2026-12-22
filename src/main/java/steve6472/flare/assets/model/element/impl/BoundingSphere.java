package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Vector3f;
import steve6472.core.util.ExtraCodecs;
import steve6472.flare.assets.model.element.BoundingElement;
import steve6472.flare.assets.model.element.Element;

import java.util.UUID;

/**
 * Created by steve6472
 * Date: 7/29/2026
 * Project: Flare <br>
 *
 */
public record BoundingSphere(UUID uuid, Vector3f position, float radius, boolean collision, boolean hitbox) implements BoundingElement
{
    public static final MapCodec<BoundingSphere> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.UUID.fieldOf("uuid").forGetter(BoundingSphere::uuid),
        ExtraCodecs.VEC_3F.fieldOf("position").forGetter(BoundingSphere::position),
        Codec.FLOAT.fieldOf("radius").forGetter(BoundingSphere::radius),
        Codec.BOOL.fieldOf("collision").forGetter(BoundingSphere::collision),
        Codec.BOOL.fieldOf("hitbox").forGetter(BoundingSphere::hitbox)
    ).apply(instance, BoundingSphere::new));

    @Override
    public MapCodec<? extends Element> codec()
    {
        return CODEC;
    }
}
