package steve6472.flare.assets.model.animation;

import com.mojang.serialization.Codec;
import steve6472.core.registry.StringValue;

/**
 * Created by steve6472
 * Date: 8/17/2024
 * Project: Flare <br>
 */
public enum Interpolation implements StringValue
{
    LINEAR("linear"),
    CATMULLROM("catmullrom"),
    BEZIER("bezier"),
    STEP("step");

    public static final Codec<Interpolation> CODEC = StringValue.fromValues(Interpolation::values);

    private final String value;

    Interpolation(String value)
    {
        this.value = value;
    }

    public boolean isLinear()
    {
        return this == LINEAR;
    }

    public boolean isCatmullRom()
    {
        return this == CATMULLROM;
    }

    public boolean isBezier()
    {
        return this == BEZIER;
    }

    public boolean isStep()
    {
        return this == STEP;
    }

    @Override
    public String stringValue()
    {
        return value;
    }
}
