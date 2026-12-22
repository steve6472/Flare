package steve6472.flare.assets.model.element.impl;

import com.mojang.serialization.Codec;
import org.joml.Vector4f;
import steve6472.core.util.ExtraCodecs;

/**
 * Created by steve6472
 * Date: 9/1/2026
 * Project: Flare <br>
 *
 */
public class MutableUVRect
{
    public static final Codec<MutableUVRect> CODEC = ExtraCodecs.VEC_4F.xmap(v -> new MutableUVRect(v.x, v.y, v.z, v.w), MutableUVRect::toOrigVector);

    private final float origMinU, origMaxU, origMinV, origMaxV;
    private float minU, maxU, minV, maxV;

    public MutableUVRect()
    {
        this(0, 0, 1, 1);
    }

    public MutableUVRect(float origMinU, float origMaxU, float origMinV, float origMaxV)
    {
        this.origMinU = minU = origMinU;
        this.origMaxU = maxU = origMaxU;
        this.origMinV = minV = origMinV;
        this.origMaxV = maxV = origMaxV;
    }

    public void fix(Vector4f spriteUv)
    {
        minU = mapUV(origMinU, spriteUv.x, spriteUv.z);
        maxU = mapUV(origMaxU, spriteUv.y, spriteUv.w);
        minV = mapUV(origMinV, spriteUv.x, spriteUv.z);
        maxV = mapUV(origMaxV, spriteUv.y, spriteUv.w);
    }

    private float mapUV(float in, float outMin, float outMax)
    {
        return in * (outMax - outMin) + outMin;
    }

    public float x()
    {
        return minU;
    }

    public float y()
    {
        return maxU;
    }

    public float z()
    {
        return minV;
    }

    public float w()
    {
        return maxV;
    }

    private Vector4f toOrigVector()
    {
        return new Vector4f(origMinU, origMaxU, origMinV, origMaxV);
    }
}
