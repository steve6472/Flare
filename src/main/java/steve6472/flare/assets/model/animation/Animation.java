package steve6472.flare.assets.model.animation;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import steve6472.core.log.Log;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

public record Animation(String name, float length, LoopMode loop, Map<UUID, Animator> animators, EffectAnimator effects)
{
    private static final Logger LOGGER = Log.getLogger(Animation.class);
    private static final String EFFECTS = "effects";

    private static final Codec<AnimatorsProxy> ANIMATORS_PROXY = Codec.unboundedMap(Codec.STRING, Codec.PASSTHROUGH).xmap(map ->
    {
        Map<UUID, Animator> animators = new HashMap<>();
        EffectAnimator effects = EffectAnimator.EMPTY;

        for (Map.Entry<String, Dynamic<?>> stringDynamicEntry : map.entrySet())
        {
            String key = stringDynamicEntry.getKey();
            Dynamic<?> value = stringDynamicEntry.getValue();
            if (EFFECTS.equals(key))
            {
                LOGGER.info("Effects found: " + value);
                DataResult<? extends Pair<EffectAnimator, ?>> decode = EffectAnimator.CODEC.decode(value);
                effects = decode.getOrThrow().getFirst();
            } else
            {
                DataResult<? extends Pair<Animator, ?>> decode = Animator.CODEC.decode(value);
                Animator animator = decode.getOrThrow().getFirst();
                animators.put(UUID.fromString(key), animator);
            }
        }

        return new AnimatorsProxy(Map.copyOf(animators), effects);
    }, proxy ->
    {
        Map<String, Dynamic<?>> map = new HashMap<>();

        // This may not be correct, not sure how to return Dynamic properly
        if (!proxy.effects().isEmpty())
        {
            map.put(EFFECTS, new Dynamic<>(JavaOps.INSTANCE, proxy.effects()));
        }

        proxy.animators.forEach((uuid, animator) -> map.put(uuid.toString(), new Dynamic<>(JavaOps.INSTANCE, animator)));

        return map;
    });

    public static final Codec<Animation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("name").forGetter(Animation::name),
        Codec.FLOAT.fieldOf("length").forGetter(Animation::length),
        LoopMode.CODEC.optionalFieldOf("loop", LoopMode.ONCE).forGetter(Animation::loop),
        ANIMATORS_PROXY.fieldOf("animators").forGetter(Animation::makeProxy)
    ).apply(instance, Animation::new));

    private Animation(String name, float length, LoopMode loop, AnimatorsProxy proxy)
    {
        this(name, length, loop, proxy.animators, proxy.effects);
    }

    private AnimatorsProxy makeProxy()
    {
        return null;
    }

    private record AnimatorsProxy(Map<UUID, Animator> animators, EffectAnimator effects) {}
}