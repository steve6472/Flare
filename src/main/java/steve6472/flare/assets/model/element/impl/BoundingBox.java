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
 * Date: 7/30/2026
 * Project: Flare <br>
 *
 */
public record BoundingBox(UUID uuid, Vector3f from, Vector3f to, boolean collision, boolean hitbox) implements BoundingElement
{
    public static final MapCodec<BoundingBox> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.UUID.fieldOf("uuid").forGetter(BoundingBox::uuid),
        ExtraCodecs.VEC_3F.fieldOf("from").forGetter(BoundingBox::from),
        ExtraCodecs.VEC_3F.fieldOf("to").forGetter(BoundingBox::to),
        Codec.BOOL.fieldOf("collision").forGetter(BoundingBox::collision),
        Codec.BOOL.fieldOf("hitbox").forGetter(BoundingBox::hitbox)
    ).apply(instance, BoundingBox::new));

    @Override
    public MapCodec<? extends Element> codec()
    {
        return CODEC;
    }
}
