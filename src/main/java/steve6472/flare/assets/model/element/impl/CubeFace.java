package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import steve6472.core.registry.Key;
import steve6472.flare.FlareConstants;

import java.util.Optional;

/**
 * Created by steve6472
 * Date: 7/18/2026
 * Project: Flare <br>
 *
 */
public record CubeFace(MutableUVRect uv, Key texture)
{
    public static final Codec<CubeFace> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        MutableUVRect.CODEC.optionalFieldOf("uv", new MutableUVRect()).forGetter(CubeFace::uv),
        FlareConstants.FLARE_KEY_CODEC.optionalFieldOf("texture").forGetter(o -> Optional.of(o.texture))
    ).apply(instance, CubeFace::new));

    private CubeFace(MutableUVRect uv, @SuppressWarnings("OptionalUsedAsFieldOrParameterType") Optional<Key> texture)
    {
        MutableUVRect realUV = texture.isPresent() ? uv : new MutableUVRect();
        this(realUV, texture.orElse(FlareConstants.ERROR_TEXTURE));
    }
}
