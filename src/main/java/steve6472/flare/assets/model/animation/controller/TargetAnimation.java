package steve6472.flare.assets.model.animation.controller;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import steve6472.orlang.codec.OrBoolValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by steve6472
 * Date: 9/11/2026
 * Project: Flare <br>
 */
public record TargetAnimation(String animationName, OrBoolValue condition)
{
    /// Blockbench allows empty condition fields which result in always starting specified animation -> simply a constant true
    private static final Codec<OrBoolValue> EMPTY_TRUE_OR_CONDITION = Codec.withAlternative(Codec.STRING.comapFlatMap(str ->
    {
        if (str.isBlank())
            return DataResult.success(OrBoolValue.constant(true));
        else
            return DataResult.error(() -> "Not an empty string");
    }, _ -> ""), OrBoolValue.CODEC);

    public static final Codec<List<TargetAnimation>> CODEC = Codec.unboundedMap(Codec.STRING, EMPTY_TRUE_OR_CONDITION).xmap(map -> {
        List<TargetAnimation> list = new ArrayList<>(map.size());
        map.forEach((key, value) -> list.add(new TargetAnimation(key, value)));
        return list;
    }, list -> {
        Map<String, OrBoolValue> map = new HashMap<>(list.size());
        list.forEach(anim -> map.put(anim.animationName(), anim.condition()));
        return map;
    });
}
