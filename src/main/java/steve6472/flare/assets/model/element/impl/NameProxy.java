package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

// TODO: possibly move name from inside meta to root of Group if it is needed by animations (doubt)
record NameProxy(String name)
{
    public static final Codec<NameProxy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("name").forGetter(NameProxy::name)
    ).apply(instance, NameProxy::new));
}