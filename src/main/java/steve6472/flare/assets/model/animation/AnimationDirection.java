package steve6472.flare.assets.model.animation;

/**
 * Created by steve6472
 * Date: 9/16/2026
 * Project: Flare <br>
 *
 */
public enum AnimationDirection
{
    FORWARD, BACKWARD;

    public int modifier()
    {
        return this == FORWARD ? 1 : -1;
    }
}
