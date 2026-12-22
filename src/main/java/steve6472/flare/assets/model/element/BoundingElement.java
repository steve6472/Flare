package steve6472.flare.assets.model.element;

/**
 * Created by steve6472
 * Date: 7/29/2026
 * Project: Flare <br>
 * Exists for easier iteration and filtering
 */
public interface BoundingElement extends Element
{
    boolean collision();
    boolean hitbox();
}
