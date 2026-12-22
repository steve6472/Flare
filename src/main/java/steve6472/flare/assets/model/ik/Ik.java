package steve6472.flare.assets.model.ik;

/**
 * Created by steve6472
 * Date: 9/19/2024
 * Project: Flare <br>
 */
public class Ik
{/*
    public static boolean DEBUG_RENDER = false;

    AnimationTicker ticker;
    private AnimationController controller;
    private Map<UUID, IkThing> map = new HashMap<>();
    private LoadedModel model;

    public Ik(LoadedModel model, AnimationTicker ticker, AnimationController controller)
    {
        this.model = model;
        this.ticker = ticker;
        this.controller = controller;
        create();
    }

    private void create()
    {
        // TODO: Either locator or outliner
        for (NullObjectElement nullObjectElement : model.getElementsWithType(NullObjectElement.class))
        {
            if (nullObjectElement.ikTarget().isBlank()) continue;

            // Get target
            model.getElementByUUID(UUID.fromString(nullObjectElement.ikTarget())).ifPresent(ikTarget -> {
                // Get targets parent outliner element
                model.getOutlinerByChildElementUUID(ikTarget.uuid()).ifPresent(outliner -> {
                    IkThing thing = new IkThing(model, outliner, nullObjectElement, ((LocatorElement) ikTarget), ticker);
                    map.put(nullObjectElement.uuid(), thing);
                });
            });
        }
    }

    public void tick(OutlinerUUID child, Matrix4f transform, double animTime, SkinData skinData, OrlangEnvironment env)
    {
//        IkThing ikThing = map.get(child.uuid());
//        if (ikThing != null)
//        {
//            Matrix4f newerTransform = new Matrix4f(transform);
//            controller.animateBone(child.uuid().toString(), KeyframeType.POSITION, animTime, newerTransform, true);
//            Vector3f endEffector = new Vector3f(noe.position());
//            newerTransform.transformPosition(endEffector);
//            controller.addCube(BLUE, endEffector, 0.04f);
//            ikThing.tick(endEffector, skinData);
//        }

        model.getElementByUUIDWithType(NullObjectElement.class, child.uuid()).ifPresent(element -> {
            Matrix4f newerTransform = new Matrix4f(transform);
            ticker.animateBone(element.uuid().toString(), KeyframeType.POSITION, animTime, newerTransform, false, env);
            Vector3f endEffector = new Vector3f(element.position());
            newerTransform.transformPosition(endEffector);

            controller.setNullObject(element.name(), endEffector);

            if (DEBUG_RENDER)
                addDebugObjectForFrame(lineCube(endEffector, 0.04f, BLUE));

            if (!element.ikTarget().isBlank())
            {
                IkThing thing = map.get(element.uuid());
                if (thing != null)
                {
                    thing.tick(endEffector, skinData);
                }
            }
        });
    }*/
}
