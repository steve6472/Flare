package steve6472.flare.assets.model.primitive;

import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import steve6472.flare.FlareConstants;
import steve6472.flare.assets.model.*;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.GeometryElement;
import steve6472.flare.assets.model.element.NamedElement;
import steve6472.flare.assets.model.element.impl.GroupElement;
import steve6472.flare.assets.model.element.impl.LocatorElement;
import steve6472.flare.registry.VkSetup;
import steve6472.flare.struct.def.Vertex;

import java.util.*;

/**
 * Created by steve6472
 * Date: 9/12/2026
 * Project: Flare <br>
 *
 */
public final class PrimitiveCreator
{
    private PrimitiveCreator() {}

    public static void makeErrorModel(VkSetup setup)
    {
        VkModel staticModel = new VkModel();
        FlatElements flatElements = new FlatElements(ErrorModel.INSTANCE);
        GroupAnimModel groupAnimModel = new GroupAnimModel(ErrorModel.INSTANCE, flatElements);
        HashMap<UUID, Matrix4f> transforms = new HashMap<>();
        transforms.put(ErrorModel.INSTANCE.elements().getFirst().uuid(), new Matrix4f());

        PrimitiveStaticModel staticModelVertex = PrimitiveCreator.toStaticModel(groupAnimModel, flatElements, transforms);
        staticModel.createVertexBuffer(setup.device(), setup.commands(), setup.graphicsQueue(), staticModelVertex);
        ((ModelImpl) ErrorModel.VK_INSTANCE).modelStatic = staticModel;
    }

    public static Model makeModel(LoadedModel loadedModel, VkSetup setup)
    {
        ModelImpl model = new ModelImpl();

        FlatElements flatElements = new FlatElements(loadedModel);
        // TODO: the following must also be concidered as animated: children of the group null_object is in assuming it's acting as IK node
        // (in case the null_object is in the root, then all groups are animated for that target)
        GroupAnimModel groupAnimModel = new GroupAnimModel(loadedModel, flatElements);
        Map<UUID, Matrix4f> transforms = getTransforms(loadedModel);
        List<BasicLocatorInfo> locators = new ArrayList<>();

        PrimitiveStaticModel primitiveStaticModel = PrimitiveCreator.toStaticModel(groupAnimModel, flatElements, transforms);
        if (!primitiveStaticModel.positions.isEmpty())
        {
            VkModel staticModel = new VkModel();
            staticModel.createVertexBuffer(setup.device(), setup.commands(), setup.graphicsQueue(), primitiveStaticModel);
            model.modelStatic = staticModel;
        }

        if (groupAnimModel.entries().length != 0)
        {
            PrimitiveSkinModel animatedElementModel = PrimitiveCreator.toAnimatedElementModel(groupAnimModel, flatElements, transforms);
            if (!animatedElementModel.transformationIndicies.isEmpty())
            {
                VkModel animatedModel = new VkModel();
                animatedModel.createVertexBuffer(setup.device(), setup.commands(), setup.graphicsQueue(), animatedElementModel);
                model.modelAnimated = animatedModel;

                List<ModelBone> bones = new ArrayList<>();
                for (GroupAnimModel.Bone entry : groupAnimModel.entries())
                {
                    if (FlareConstants.Debug.ANIMATION_BONE_NAMES)
                    {
                        flatElements
                            .getByUUID(entry.uuid())
                            .ifPresentOrElse(
                                e -> bones.add(new ModelBoneDebug(entry.uuid(), entry.id(), entry.parentId(), entry.pivot(), e.element() instanceof NamedElement na ? na.name() : "unnamed")),
                                () -> bones.add(new ModelBoneDebug(entry.uuid(), entry.id(), entry.parentId(), entry.pivot(), "unnamed"))
                            );
                    } else
                    {
                        bones.add(new ModelBoneImpl(entry.uuid(), entry.id(), entry.parentId(), entry.pivot()));
                    }

                    // Add animated locators
                    for (UUID nonAnimatorGroup : entry.nonAnimatorGroups())
                    {
                        flatElements.getByUUID(nonAnimatorGroup).ifPresent(elementEntry ->
                        {
                            if (elementEntry.element() instanceof LocatorElement loc)
                            {
                                locators.add(new BasicLocatorInfo(entry.id(), loc.uuid(), loc.name(), loc.position()));
                            }
                        });
                    }
                }
                model.bones = List.copyOf(bones);
            }
        }

        Set<UUID> allAnimated = groupAnimModel.getAllAnimated();
        for (FlatElements.Entry entry : flatElements.entries)
        {
            if (allAnimated != null && allAnimated.contains(entry.element().uuid()))
                continue;

            if (entry.element() instanceof LocatorElement loc)
            {
                locators.add(new BasicLocatorInfo(BasicLocatorInfo.NOT_ANIMATED_INDEX, loc.uuid(), loc.name(), loc.position()));
            }
        }

        model.locators = List.copyOf(locators);

        return model;
    }

    private static PrimitiveStaticModel toStaticModel(GroupAnimModel groupAnimModel, FlatElements flatElements, Map<UUID, Matrix4f> transforms)
    {
        PrimitiveStaticModel model = new PrimitiveStaticModel(Vertex.POS3F_NORMAL_UV);

        List<GeometryElement> elementsToAdd = new ArrayList<>();
        Set<UUID> allAnimated = groupAnimModel.getAllAnimated();

        for (FlatElements.Entry entry : flatElements.entries)
        {
            if (entry.element() instanceof GroupElement groupElement)
            {
                if (allAnimated != null && allAnimated.contains(groupElement.uuid()))
                    continue;

                groupElement.elements().stream()
                    .filter(e -> e instanceof GeometryElement)
                    .map(e -> (GeometryElement) e)
                    .forEach(elementsToAdd::add);
            } else if (entry.parentId() == -1)
            {
                if (entry.element() instanceof GeometryElement geometryElement)
                {
                    elementsToAdd.add(geometryElement);
                }
            }
        }

        elementsToAdd.forEach(meshElement -> {
            List<Vector3f> vertices = meshElement.toVertices();
            vertices.forEach(transforms.get(meshElement.uuid())::transformPosition);
            model.positions.addAll(vertices);

            List<Vector3f> normals = meshElement.toNormals();
            // TODO: fix normals of transformed objects
            normals.forEach(Vector3f::normalize);
            model.normals.addAll(normals);

            model.texCoords.addAll(meshElement.toUVs());
        });

        return model;
    }

    private static PrimitiveSkinModel toAnimatedElementModel(GroupAnimModel groupAnimModel, FlatElements flatElements, Map<UUID, Matrix4f> transforms)
    {
        PrimitiveSkinModel model = new PrimitiveSkinModel(Vertex.ANIMATED_GROUP);

        for (GroupAnimModel.Bone entry : groupAnimModel.entries())
        {
            // Collect groups that should be included (union of root and non-animator groups)
            Set<Element> elements = new HashSet<>();
            elements.add(flatElements.getByUUID(entry.uuid()).orElseThrow().element());
            entry.nonAnimatorGroups().forEach(uuid -> elements.add(flatElements.getByUUID(uuid).orElseThrow().element()));

            // Iterate through groups and their elements, add these animated elements to the model
            elements.forEach(element ->
            {
                if (element instanceof GroupElement group)
                {
                    group.elements().stream()
                    .filter(e -> e instanceof GeometryElement)
                    .map(e -> (GeometryElement) e)
                    .forEach(geom ->
                    {
                        List<Vector3f> vertices = geom.toVertices();
                        vertices.forEach(transforms.get(geom.uuid())::transformPosition);
                        model.positions.addAll(vertices);

                        List<Vector3f> normals = geom.toNormals();
                        normals.forEach(Vector3f::normalize);
                        model.normals.addAll(normals);

                        model.texCoords.addAll(geom.toUVs());

                        for (int i = 0; i < vertices.size(); i++)
                        {
                            model.transformationIndicies.add(entry.id() + 1);
                        }
                    });
                }
            });
        }

        return model;
    }

    private static @NotNull Map<UUID, Matrix4f> getTransforms(LoadedModel loadedModel)
    {
        Map<UUID, Matrix4f> transforms = new HashMap<>();
        loadedModel.iterate((element, transform) ->
        {
            if (element instanceof GeometryElement geometryElement)
            {
                transforms.put(geometryElement.uuid(), transform);
            }
        }, true);
        return transforms;
    }
}
