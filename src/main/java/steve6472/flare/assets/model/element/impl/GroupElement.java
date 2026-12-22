package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Vector3f;
import steve6472.core.util.ExtraCodecs;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.NamedElement;
import steve6472.flare.assets.model.element.TransformElement;

import java.util.List;
import java.util.UUID;

/**
 * Created by steve6472
 * Date: 7/19/2026
 * Project: Flare <br>
 *
 */
public record GroupElement(UUID uuid, String name, Vector3f origin, Vector3f rotation, List<Element> elements) implements Element, NamedElement, TransformElement
{
    public static final MapCodec<GroupElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.UUID.fieldOf("uuid").forGetter(GroupElement::uuid),
        NameProxy.CODEC.fieldOf("meta").xmap(NameProxy::name, NameProxy::new).forGetter(GroupElement::name),
        ExtraCodecs.VEC_3F.fieldOf("origin").forGetter(GroupElement::origin),
        ExtraCodecs.VEC_3F.fieldOf("rotation").forGetter(GroupElement::rotation),
        Element.CODEC.listOf().fieldOf("elements").forGetter(GroupElement::elements)
    ).apply(instance, GroupElement::new));

    @Override
    public MapCodec<? extends Element> codec()
    {
        return CODEC;
    }
}
