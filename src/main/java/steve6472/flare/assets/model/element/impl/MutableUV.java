package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import org.joml.Vector2f;
import org.joml.Vector4f;
import steve6472.core.util.ExtraCodecs;

/**
 * Created by steve6472
 * Date: 9/1/2026
 * Project: Flare <br>
 *
 */
public class MutableUV
{
    public static final Codec<MutableUV> CODEC = ExtraCodecs.VEC_2F.xmap(v -> new MutableUV(v.x, v.y), MutableUV::toOrigVector);

    private final float origU, origV;
    private float u, v;

    public MutableUV()
    {
        this(0, 1);
    }

    public MutableUV(float origU, float origV)
    {
        this.origU = u = origU;
        this.origV = v = origV;
    }

    public void fix(Vector4f spriteUv)
    {
        u = mapUV(origU, spriteUv.x, spriteUv.z);
        v = mapUV(origV, spriteUv.y, spriteUv.w);
    }

    private float mapUV(float in, float outMin, float outMax)
    {
        return in * (outMax - outMin) + outMin;
    }

    public float x()
    {
        return u;
    }

    public float y()
    {
        return v;
    }

    private Vector2f toOrigVector()
    {
        return new Vector2f(origU, origV);
    }
}
