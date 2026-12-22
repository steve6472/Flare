package steve6472.flare.assets.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.joml.Matrix4f;
import steve6472.flare.assets.atlas.Atlas;
import steve6472.flare.assets.model.animation.Animation;
import steve6472.flare.assets.model.animation.controller.LoadedController;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.impl.GroupElement;
import steve6472.flare.assets.model.element.GeometryElement;
import steve6472.flare.assets.model.element.TransformElement;

import java.util.*;

/**
 * Created by steve6472
 * Date: 7/19/2026
 * Project: Flare <br>
 *
 */
public record LoadedModel(List<Element> elements, List<Animation> animations, Map<String, LoadedController> controllers)
{
    public static final Codec<LoadedModel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Element.CODEC.listOf().fieldOf("elements").forGetter(LoadedModel::elements),
        Animation.CODEC.listOf().optionalFieldOf("animations", List.of()).forGetter(LoadedModel::animations),
        Codec.unboundedMap(Codec.STRING, LoadedController.CODEC).optionalFieldOf("controllers", Map.of()).forGetter(LoadedModel::controllers)
    ).apply(instance, LoadedModel::new));

    public LoadedModel(List<Element> elements)
    {
        this(elements, List.of(), Map.of());
    }

    public Animation getAnimation(String name)
    {
        return animations.stream().filter(anim -> anim.name().equals(name)).findFirst().orElseThrow();
    }

    public void fixUvs(Atlas atlas)
    {
        iterate((element, _) -> {
            if (element instanceof GeometryElement meshElement)
                meshElement.fixUvs(atlas);
        }, false);
    }

    @FunctionalInterface
    public interface IterationData
    {
        void apply(Element element, Matrix4f elementTransform);
    }

    public void iterate(IterationData iterationData, boolean computeTransform)
    {
        for (Element element : elements)
        {
            iterateRec(iterationData, element, computeTransform ? new Matrix4f() : null);
        }
    }

    private void iterateRec(IterationData iterationData, Element element, Matrix4f parentTransform)
    {
        Matrix4f currentMatrix = parentTransform == null ? null : new Matrix4f(parentTransform);

        if (element instanceof TransformElement transformElement && currentMatrix != null)
        {
            currentMatrix.translate(transformElement.origin());
            currentMatrix.rotateX(transformElement.rotation().x);
            currentMatrix.rotateY(transformElement.rotation().y);
            currentMatrix.rotateZ(transformElement.rotation().z);
            currentMatrix.translate(-transformElement.origin().x, -transformElement.origin().y, -transformElement.origin().z);
        }

        iterationData.apply(element, currentMatrix);

        if (element instanceof GroupElement groupElement)
        {
            for (Element child : groupElement.elements())
            {
                iterateRec(iterationData, child, currentMatrix);
            }
        }
    }
}
