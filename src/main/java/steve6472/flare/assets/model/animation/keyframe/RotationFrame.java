package steve6472.flare.assets.model.animation.keyframe;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import steve6472.flare.assets.model.animation.Interpolation;
import steve6472.orlang.codec.OrVec3;

/**
 * Created by steve6472
 * Date: 8/2/2026
 * Project: Flare <br>
 *
 */
public record RotationFrame(Interpolation interpolation, Either<Pair<OrVec3, OrVec3>, OrVec3> value, BezierData bezierData) implements Keyframe, EitherOrVec3Keyframe
{
    public static final MapCodec<RotationFrame> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Interpolation.CODEC.fieldOf("interpolation").forGetter(RotationFrame::interpolation),
        ORVEC3_DATAPOINT.forGetter(RotationFrame::value),
        BezierData.CODEC.optionalFieldOf("bezier_data", BezierData.EMPTY).forGetter(RotationFrame::bezierData)
    ).apply(instance, RotationFrame::new));

    @Override
    public MapCodec<? extends Keyframe> codec()
    {
        return CODEC;
    }
}
