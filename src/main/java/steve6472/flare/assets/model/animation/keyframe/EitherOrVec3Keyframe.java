package steve6472.flare.assets.model.animation.keyframe;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import steve6472.flare.assets.model.animation.Interpolation;
import steve6472.orlang.codec.OrVec3;

/**
 * Created by steve6472
 * Date: 11/26/2026
 * Project: Flare <br>
 *
 */
public interface EitherOrVec3Keyframe
{
    Interpolation interpolation();
    Either<Pair<OrVec3, OrVec3>, OrVec3> value();
    BezierData bezierData();
}
