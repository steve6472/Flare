package steve6472.test;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import steve6472.core.registry.Holder;
import steve6472.core.registry.Key;
import steve6472.flare.assets.model.Model;
import steve6472.flare.assets.model.ErrorModel;
import steve6472.flare.assets.model.VkModel;
import steve6472.flare.core.FrameInfo;
import steve6472.flare.registry.BuiltInFlareRegistries;
import steve6472.flare.render.SBOTransfromArray;
import steve6472.flare.render.StaticModelRenderImpl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Created by steve6472
 * Date: 7/18/2026
 * Project: Flare <br>
 *
 */
public class StaticRenderSystem extends StaticModelRenderImpl
{
    private record Entity(int modelIndex, Vector3f position, Vector3f scale, Quaternionf rotation) {}
    private final List<Entity> entities = new ArrayList<>(4);

    private VkModel getModel(String testId)
    {
        return getModel(TestApp.key(testId));
    }

    private VkModel getModel(Key key)
    {
        Optional<Holder.Reference<Model>> modelReference = BuiltInFlareRegistries.MODEL.get(key);
        if (modelReference.isPresent())
        {
            return modelReference.get().value().asStatic().orElse(null);
        } else
        {
            return ErrorModel.VK_INSTANCE.asStatic().orElseThrow();
        }
    }

    private SBOTransfromArray<VkModel>.Area addArea(SBOTransfromArray<VkModel> transfromArray, String testId)
    {
        VkModel model = getModel(testId);
        if (model == null)
            return null;

        return transfromArray.addArea(model);
    }

    private SBOTransfromArray<VkModel>.Area addArea(SBOTransfromArray<VkModel> transfromArray, Key key)
    {
        VkModel model = getModel(key);
        if (model == null)
            return null;

        return transfromArray.addArea(model);
    }

    private void addEntity(SBOTransfromArray<VkModel>.Area area, Vector3f position, Vector3f scale, Quaternionf rotation)
    {
        if (area == null)
            return;
        entities.add(new Entity(area.index(), position, scale, rotation));
    }

    @Override
    protected void init(SBOTransfromArray<VkModel> transfromArray)
    {
        entities.clear();

        var ball = addArea(transfromArray, "ball");
        var cube = addArea(transfromArray, "cube");
        var pebble = addArea(transfromArray, "mesh_pebble");
        var rainbowInAPot = addArea(transfromArray, "rainbow_in_a_pot");
        var fire = addArea(transfromArray, "fire");

//        var testAnim = addArea(transfromArray, "anim/test_anim");
//        var testAnim = addArea(transfromArray, TestApp.workshopKey("dead_traveler_skeleton"));
        var testAnim = addArea(transfromArray, TestApp.workshopKey("rot_test"));
//        var translation = addArea(transfromArray, "anim/translation");
//        var translation = addArea(transfromArray, "anim/debug_model_rotations");

        addEntity(ball, new Vector3f(2, 0, 0), new Vector3f(1.0f), new Quaternionf());
        addEntity(cube, new Vector3f(4, 0, 0), new Vector3f(1.0f), new Quaternionf());
        addEntity(pebble, new Vector3f(6, 0, 0), new Vector3f(1.0f), new Quaternionf());
        addEntity(rainbowInAPot, new Vector3f(8, 0, 0), new Vector3f(1.0f), new Quaternionf());
        addEntity(fire, new Vector3f(10, 0, 0), new Vector3f(1.0f), new Quaternionf());
//        addEntity(testAnim, new Vector3f(0, 0, 0), new Vector3f(1.0f), new Quaternionf());
//        addEntity(translation, new Vector3f(0, 0, 0), new Vector3f(1.0f), new Quaternionf());
    }

    @Override
    public void updateTransformArray(SBOTransfromArray<VkModel> transfromArray, FrameInfo frameInfo)
    {
        transfromArray.sort(entities, a -> a.modelIndex);
        var lastArea = transfromArray.getAreaByIndex(0);
        for (Entity entity : entities)
        {
            if (lastArea == null || lastArea.index() != entity.modelIndex)
                lastArea = transfromArray.getAreaByIndex(entity.modelIndex);

            Matrix4f mat = new Matrix4f();
            mat.rotate(entity.rotation);
            mat.translate(entity.position);
            mat.scale(entity.scale);
            lastArea.updateTransform(mat);
        }
    }
}
