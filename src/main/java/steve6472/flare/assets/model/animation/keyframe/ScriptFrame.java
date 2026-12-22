package steve6472.flare.assets.model.animation.keyframe;

import com.mojang.serialization.MapCodec;
import steve6472.core.log.Log;

import java.util.logging.Logger;

/**
 * Created by steve6472
 * Date: 9/1/2026
 * Project: Flare <br>
 *
 */
public record ScriptFrame(/*String script*/) implements Keyframe
{
    private static final Logger LOGGER = Log.getLogger(ScriptFrame.class);
    /*

    Behavior must never be controlled by animations.
    Animations must always be only audio-visual.

    public static final MapCodec<ScriptFrame> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.STRING.fieldOf("value").forGetter(ScriptFrame::script)
    ).apply(instance, ScriptFrame::new));
    */

    public static final MapCodec<ScriptFrame> CODEC = MapCodec.unit(ScriptFrame::new);

    public ScriptFrame
    {
        LOGGER.warning("Scripts are disabled in Flare, no behavior can be allowed to be controlled from animations.");
        LOGGER.warning("The option for script keyframe exists only so loading models with this keyframe doesn't crash, they should be removed in the future from the blockbench plugin.");
    }

    @Override
    public MapCodec<? extends Keyframe> codec()
    {
        return CODEC;
    }
}
