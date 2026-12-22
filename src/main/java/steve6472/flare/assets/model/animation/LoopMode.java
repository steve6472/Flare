package steve6472.flare.assets.model.animation;

import com.mojang.serialization.Codec;
import steve6472.core.registry.StringValue;

/**
 * Created by steve6472
 * Date: 8/17/2024
 * Project: Flare <br>
 */
public enum LoopMode implements StringValue
{
    ONCE("once"), HOLD_LAST_FRAME("hold"), LOOP("loop");

    public static final Codec<LoopMode> CODEC = StringValue.fromValues(LoopMode::values);

    private final String value;

    LoopMode(String value)
    {
        this.value = value;
    }

    @Override
    public String stringValue()
    {
        return value;
    }
}
