package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Vector3f;
import steve6472.core.util.ExtraCodecs;
import steve6472.flare.FlareConstants;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.NamedElement;

import java.util.UUID;

/**
 * Created by steve6472
 * Date: 8/17/2024
 * Project: Flare <br>
 */
public record LocatorElement(UUID uuid, String name, Vector3f position, Vector3f rotation, boolean ignoreInheretedScale) implements NamedElement
{
    public static final MapCodec<LocatorElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.UUID.fieldOf("uuid").forGetter(o -> o.uuid),
        NameProxy.CODEC.fieldOf("meta").xmap(NameProxy::name, NameProxy::new).forGetter(LocatorElement::name),
        ExtraCodecs.VEC_3F.fieldOf("position").forGetter(o -> o.position),
        ExtraCodecs.VEC_3F.fieldOf("rotation").forGetter(o -> o.rotation),
        Codec.BOOL.fieldOf("ignore_inherited_scale").forGetter(o -> o.ignoreInheretedScale)
        ).apply(instance, LocatorElement::new)
    );

    @Override
    public MapCodec<? extends Element> codec()
    {
        return CODEC;
    }
}
