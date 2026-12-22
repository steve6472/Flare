package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Vector3f;
import steve6472.core.util.ExtraCodecs;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.NamedElement;

import java.util.UUID;

/**
 * Created by steve6472
 * Date: 8/17/2024
 * Project: Flare <br>
 */
public record NullObjectElement(UUID uuid, String name, Vector3f position, String ikTarget, String ikSource, boolean lockIkTargetRotation) implements NamedElement
{
    public static final MapCodec<NullObjectElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.UUID.fieldOf("uuid").forGetter(o -> o.uuid),
        NameProxy.CODEC.fieldOf("meta").xmap(NameProxy::name, NameProxy::new).forGetter(NullObjectElement::name),
        ExtraCodecs.VEC_3F.fieldOf("position").forGetter(o -> o.position),
        Codec.STRING.fieldOf("ik_target").forGetter(o -> o.ikTarget),
        Codec.STRING.fieldOf("ik_source").forGetter(o -> o.ikTarget),
        Codec.BOOL.fieldOf("lock_ik_target_rotation").forGetter(o -> o.lockIkTargetRotation)
        ).apply(instance, NullObjectElement::new)
    );

    @Override
    public MapCodec<? extends Element> codec()
    {
        return CODEC;
    }
}
