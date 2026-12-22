package steve6472.flare.assets.model.animation.keyframe;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import steve6472.core.registry.Registry;
import steve6472.core.registry.Typed;
import steve6472.flare.registry.BuiltInFlareRegistries;
import steve6472.orlang.codec.OrVec3;

import java.util.function.Function;

/**
 * Created by steve6472
 * Date: 8/2/2026
 * Project: Flare <br>
 *
 */
public interface Keyframe extends Typed<Keyframe>
{
    Codec<Keyframe> CODEC = BuiltInFlareRegistries.KEYFRAME_TYPE.byKeyCodec().dispatch("channel", Keyframe::codec, Function.identity());

    MapCodec<Either<Pair<OrVec3, OrVec3>, OrVec3>> ORVEC3_DATAPOINT =
        Codec.mapEither(
            Codec.mapPair(
                OrVec3.CODEC.fieldOf("pre"),
                OrVec3.CODEC.fieldOf("post")
            ),
            OrVec3.CODEC.fieldOf("value")
        );

    static void bootstrap(Registry<MapCodec<? extends Keyframe>> registry)
    {
        Registry.register(registry, "position", PositionFrame.CODEC);
        Registry.register(registry, "rotation", RotationFrame.CODEC);
        Registry.register(registry, "scale", ScaleFrame.CODEC);

        Registry.register(registry, "particle", ParticleFrame.CODEC);
        Registry.register(registry, "sound", SoundFrame.CODEC);
        Registry.register(registry, "timeline", ScriptFrame.CODEC);
    }
}
