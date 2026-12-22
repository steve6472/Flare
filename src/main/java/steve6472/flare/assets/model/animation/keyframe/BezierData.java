package steve6472.flare.assets.model.animation.keyframe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Vector3d;
import steve6472.core.util.ExtraCodecs;

/**
 * Created by steve6472
 * Date: 9/20/2026
 * Project: Flare <br>
 *
 */
public record BezierData(boolean linked, Vector3d leftTime, Vector3d leftValue, Vector3d rightTime, Vector3d rightValue)
{
    public static final Codec<BezierData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.BOOL.fieldOf("linked").forGetter(BezierData::linked),
        ExtraCodecs.VEC_3D.optionalFieldOf("left_time", new Vector3d()).forGetter(BezierData::leftTime),
        ExtraCodecs.VEC_3D.optionalFieldOf("left_value", new Vector3d()).forGetter(BezierData::leftValue),
        ExtraCodecs.VEC_3D.optionalFieldOf("right_time", new Vector3d()).forGetter(BezierData::rightTime),
        ExtraCodecs.VEC_3D.optionalFieldOf("right_value", new Vector3d()).forGetter(BezierData::rightValue)
    ).apply(instance, BezierData::new));

    public static final BezierData EMPTY = new BezierData(true, new Vector3d(-0.1), new Vector3d(0), new Vector3d(0.1), new Vector3d());
}
