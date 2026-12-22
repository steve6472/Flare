package steve6472.flare.assets.model.animation.controller;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;

/**
 * Created by steve6472
 * Date: 9/11/2026
 * Project: Flare <br>
 *
 */
public record LoadedController(String initialState, Map<String, State> states)
{
    public static final Codec<LoadedController> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("initial_state").forGetter(LoadedController::initialState),
        Codec.unboundedMap(Codec.STRING, State.CODEC).fieldOf("states").forGetter(LoadedController::states)
    ).apply(instance, LoadedController::new));
}
