package steve6472.flare.assets.model.animation.controller;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import steve6472.orlang.OrlangEnvironment;
import steve6472.orlang.codec.OrBoolValue;
import steve6472.orlang.codec.OrNumValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by steve6472
 * Date: 9/11/2026
 * Project: Flare <br>
 */
public record Transition(String target, OrBoolValue condition)
{
    public static final Codec<List<Transition>> CODEC = Codec.unboundedMap(Codec.STRING, OrBoolValue.CODEC).xmap(map -> {
        List<Transition> list = new ArrayList<>(map.size());
        map.forEach((key, value) -> list.add(new Transition(key, value)));
        return list;
    }, list -> {
        Map<String, OrBoolValue> map = new HashMap<>(list.size());
        list.forEach(anim -> map.put(anim.target(), anim.condition()));
        return map;
    });

    public Transition copy()
    {
        return new Transition(target, condition.copy());
    }

    public boolean shouldTransition(OrlangEnvironment environment)
    {
        return condition.evaluateAndGet(environment);
    }
}
