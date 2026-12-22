package steve6472.test;

import com.mojang.serialization.Codec;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector2i;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;
import steve6472.core.log.Log;
import steve6472.core.registry.Key;
import steve6472.core.setting.SettingsLoader;
import steve6472.flare.Camera;
import steve6472.flare.FlareConstants;
import steve6472.flare.assets.TextureSampler;
import steve6472.flare.assets.model.element.*;
import steve6472.flare.assets.model.element.impl.*;
import steve6472.flare.core.FrameInfo;
import steve6472.flare.core.FlareApp;
import steve6472.flare.core.Setup;
import steve6472.flare.input.KeybindUpdater;
import steve6472.flare.pipeline.Pipelines;
import steve6472.flare.registry.BuiltInFlareRegistries;
import steve6472.flare.render.*;

import java.io.File;
import java.util.logging.Logger;

import static steve6472.flare.render.debug.DebugRender.*;
import static steve6472.flare.render.debug.DebugRender.RED;

/**
 * Created by steve6472
 * Date: 9/29/2024
 * Project: Flare <br>
 */
class TestApp extends FlareApp
{
    private static final Logger LOGGER = Log.getLogger(TestApp.class);
    public static final String NAMESPACE = "test";
    private static final File TEST_SETTINGS = new File("settings/test_settings.json");
    public static TestApp instance;
    public static boolean DUMP_SAMPLERS = false;
    public static final Codec<Key> TEST_KEY = Key.makeCodec(NAMESPACE);

    protected void setup(Setup setup)
    {
        instance = this;

        setup.setWindowTitle("Test Flare App");

        setup.createRegistries().addListener(_ -> TestBuiltInRegistries.bootstrap());

        setup.loadSettings().addListener(_ -> {
            SettingsLoader.loadFromJsonFile(TestRegistries.SETTING, TEST_SETTINGS);
        });
    }

    @Override
    protected Camera setupCamera()
    {
        return new Camera();
    }

    @Override
    protected void createRenderSystems()
    {
        addRenderSystem(new StaticModelRenderSystem(masterRenderer(), new StaticRenderSystem(), Pipelines.BLOCKBENCH_STATIC));
        addRenderSystem(new AnimatedGroupRenderSystem(masterRenderer(), Pipelines.SKIN));
        addRenderSystem(new UIRenderSystem(masterRenderer(), new TestUIRender(), 256f));
//        addRenderSystem(new UIFontRender(masterRenderer(), new TestFontRender()));
        addRenderSystem(new UILineRender(masterRenderer(), new DebugUILines()));

        window().callbacks().addCharCallback(key("char_input"), (_, codepoint) ->
        {
            TestFontRender.editableText += Character.toString(codepoint);
        });

        window().callbacks().addKeyCallback(key("key_input"), (_, key, scancode, action, mods) ->
        {
            if (action == GLFW.GLFW_RELEASE)
                return;

            if (key == GLFW.GLFW_KEY_BACKSPACE)
            {
                if (!TestFontRender.editableText.isEmpty())
                    TestFontRender.editableText = TestFontRender.editableText.substring(0, TestFontRender.editableText.length() - 1);
            }
        });
    }

    @Override
    public void postInit()
    {
        KeybindUpdater.updateKeybinds(TestBuiltInRegistries.KEYBIND, input());

        if (DUMP_SAMPLERS)
            dumpSamplers();

        /*
         * Test new Flare Model format
         */
/*
        EnumMap<FaceType, CubeFace> faces = new EnumMap<>(FaceType.class);
        faces.put(FaceType.NORTH, new CubeFace(new MutableUVRect(), key("snail")));
        faces.put(FaceType.EAST, new CubeFace(new MutableUVRect(), key("snail")));
        faces.put(FaceType.SOUTH, new CubeFace(new MutableUVRect(), key("snail")));
        faces.put(FaceType.WEST, new CubeFace(new MutableUVRect(), key("snail")));
        CubeElement cubeElement = new CubeElement(UUID.randomUUID(), new Vector3f(0, 0, 0), new Vector3f(1, 1, 1), 0.67f, new Vector3f(), new Vector3f(), faces);
        System.out.println(cubeElement);
        DataResult<JsonElement> jsonElementDataResult = Element.CODEC.encodeStart(JsonOps.INSTANCE, cubeElement);
        JsonElement orThrow = jsonElementDataResult.getOrThrow();
        JsonObject orThrow1 = (JsonObject) orThrow;
        orThrow1.addProperty("type", "cube");
        JsonObject emptyFace = new JsonObject();
        orThrow1.getAsJsonObject("faces").add("up", emptyFace);
        System.out.println(orThrow1);
        DataResult<Pair<Element, JsonElement>> decode = Element.CODEC.decode(JsonOps.INSTANCE, orThrow);
        if (decode.isError())
        {
            System.out.println("ERROR");
            System.out.println(decode.getPartialOrThrow().getFirst());
        }
        System.out.println(decode.getOrThrow().getFirst());
*/
    }

    private void dumpSamplers()
    {
        LOGGER.info("Dumping samplers");
        File file = getFile("/sampler");

        LOGGER.info("Generating new samplers");
        BuiltInFlareRegistries.SAMPLER.listElements().forEach(ref ->
        {
            Key key = ref.key().resource();
            LOGGER.info("Dumping " + key);
            File dumpFile = new File(file, key.namespace() + "-" + key.id().replaceAll("/", "__") + ".png");
            TextureSampler textureSampler = ref.value();
            textureSampler.texture.saveTextureAsPNG(device(), masterRenderer().getCommands(), masterRenderer().getGraphicsQueue(), dumpFile);
        });
        LOGGER.info("Finished dumping samplers");
    }

    private static @NotNull File getFile(String suffix)
    {
        File file = new File(FlareConstants.FLARE_DEBUG_FOLDER, "dumped" + suffix);
        if (file.exists())
        {
            LOGGER.info("Removing old textures");
            File[] files = file.listFiles();
            if (files != null)
            {
                for (File listFile : files)
                {
                    if (!listFile.delete())
                    {
                        LOGGER.severe("Could not delete " + listFile.getAbsolutePath());
                    }
                }
            }
        } else
        {
            if (!file.mkdirs())
            {
                LOGGER.severe("Could not create " + file.getAbsolutePath());
            }
        }
        return file;
    }

    float X = 0;
    float Y = 0;
    float Z = 0;
    float cameraDistance = 0.8f;
    boolean canControlCamera = true;

    @Override
    public void render(FrameInfo frameInfo, MemoryStack stack)
    {
        if (TestKeybinds.RELOAD.isActive())
        {
            reload();
        }

        /*
         * Debug bounding objects
         */
        BuiltInFlareRegistries.LOADED_MODEL.get(key("model")).ifPresent(ref ->
        {
            ref.value().iterate((element, transform) ->
            {
                if (!(element instanceof BoundingElement bounding))
                    return;

                Vector4f color;
                if (bounding.collision() && bounding.hitbox())
                {
                    color = new Vector4f(1, 1, 1, 1);
                } else if (bounding.collision())
                {
                    color = new Vector4f(0, 1, 0, 1);
                } else if (bounding.hitbox())
                {
                    color = new Vector4f(1, 0, 0, 1);
                } else
                {
                    color = new Vector4f(0, 0, 0, 1);
                }

                Matrix4f modelTransform = new Matrix4f();
                modelTransform.translate(-4, 0, 0);

                if (element instanceof BoundingSphere sphere)
                {
                    Matrix4f objMatrix = new Matrix4f(transform).mul(modelTransform).translate(sphere.position());
                    addDebugObjectForFrame(lineSphere(sphere.radius(), 6, color), objMatrix);
                }

                if (element instanceof BoundingCapsule capsule)
                {
                    Matrix4f objMatrix = new Matrix4f(transform).mul(modelTransform).translate(capsule.position());
                    addDebugObjectForFrame(lineCapsule(capsule.height(), capsule.radius(), 6, color), objMatrix);
                }

                if (element instanceof BoundingBox box)
                {
                    Matrix4f objMatrix = new Matrix4f(transform).mul(modelTransform);
                    addDebugObjectForFrame(lineCube(box.from(), box.to(), color), objMatrix);
                }
            }, true);
        });

        renderDebugFloor();
//        frameInfo.camera().setViewTarget(new Vector3f(-0.5f, 1.0f, 1), new Vector3f(0, 0.5f, 0));
        Vector2i mousePos = input().getMousePositionRelativeToTopLeftOfTheWindow();
        frameInfo.camera().setPerspectiveProjection(TestSettings.FOV.get(), aspectRatio(), 0.1f, 1024f);

        frameInfo.camera().center.set(X, Y, Z);

        if (canControlCamera)
        {
            frameInfo.camera().headOrbit(mousePos.x, mousePos.y, 0.4f, cameraDistance);
        } else
        {
            frameInfo.camera().oldx = mousePos.x;
            frameInfo.camera().oldy = mousePos.y;
        }

        float cameraSpeed = 0.06f;

        if (canControlCamera && TestKeybinds.SPRINT.isActive())
            cameraSpeed *= 2f;

        if (canControlCamera && TestKeybinds.SLOW.isActive())
            cameraSpeed /= 4f;

        cameraSpeed *= frameInfo.frameTime() * 60;

        if (canControlCamera && TestKeybinds.CAMERA_FAR.isActive())
            cameraDistance += cameraSpeed;
        if (canControlCamera && TestKeybinds.CAMERA_CLOSE.isActive())
            cameraDistance -= cameraSpeed;
        cameraDistance = Math.clamp(cameraDistance, 0, 16);

        if (TestKeybinds.TOGGLE_CAMERA_CONTROL.isActive())
        {
            canControlCamera = !canControlCamera;
        }

        float speed = 0.05f;

        if (canControlCamera && TestKeybinds.SPRINT.isActive())
            speed *= 5f;

        if (canControlCamera && TestKeybinds.SLOW.isActive())
            speed /= 5f;

        speed *= frameInfo.frameTime() * 60;

        Camera camera = frameInfo.camera();

        if (canControlCamera && TestKeybinds.FORWARD.isActive())
        {
            X += (float) (Math.sin(camera.yaw()) * -speed);
            Z += (float) (Math.cos(camera.yaw()) * -speed);
        }

        if (canControlCamera && TestKeybinds.BACK.isActive())
        {
            X += (float) (Math.sin(camera.yaw()) * speed);
            Z += (float) (Math.cos(camera.yaw()) * speed);
        }

        if (canControlCamera && TestKeybinds.LEFT.isActive())
        {
            X += (float) (Math.sin(camera.yaw() + Math.PI / 2.0) * -speed);
            Z += (float) (Math.cos(camera.yaw() + Math.PI / 2.0) * -speed);
        }

        if (canControlCamera && TestKeybinds.RIGHT.isActive())
        {
            X += (float) (Math.sin(camera.yaw() + Math.PI / 2.0) * speed);
            Z += (float) (Math.cos(camera.yaw() + Math.PI / 2.0) * speed);
        }

        if (canControlCamera && TestKeybinds.UP.isActive())
        {
            Y += speed;
        }

        if (canControlCamera && TestKeybinds.DOWN.isActive())
        {
            Y -= speed;
        }

        if (TestKeybinds.L.isActive())
        {
            dumpSamplers();
        }

        Key sans = Key.withNamespace("test", "default_comic_sans");
        Key debug = Key.withNamespace("test", "debug");
        Key digi = Key.withNamespace("test", "digi");

//                text().line(TextLine.fromText("Rainbow in a Pot", 0.25f), new Matrix4f().translate(0, 0.5f, 0.2f));
//        text().message(new TextMessage(List.of(TextLine.fromText("Rainbow in a Pot", 1f)), 1f, 4f, Anchor.CENTER, Billboard.FIXED, Align.CENTER));
//        text().message(new TextMessage(List.of(
//            TextLine.fromText("Rainbow ", -1f),
//            TextLine.fromText("in ", -1f),
//            TextLine.fromText("a ", -1f),
//            TextLine.fromText("Pot ", -1f, debug),
//            TextLine.fromText("Sounds very yummy :)", -1f, sans)
//        ), 0.5f, 4f, Anchor.CENTER, Billboard.FIXED, Align.CENTER));
//        text().message(new TextMessage(List.of(
//            TextLine.fromText("Hello world Hello world", -1f)
//        ), 0.5f, 3f, Anchor.CENTER, Billboard.FIXED, Align.CENTER));
//        text().line(TextLine.fromText("Helloě world", 1f)); // ě is an unknown character in the digi font
//        text().line(TextLine.fromText("Comic Sans MS", 1f, digi));
    }

    public void renderDebugFloor()
    {
        // Debug render of plane
        float density = 1f;
        int range = 64;
        float y = 0;
        float x = 0;
        for (int i = -range; i < range; i++)
        {
            addDebugObjectForFrame(line(new Vector3f(i * density, y, -range * density), new Vector3f(i * density, y, range * density), DARK_GRAY));
            addDebugObjectForFrame(line(new Vector3f(-range * density, y, i * density), new Vector3f(range * density, y, i * density), DARK_GRAY));
        }

        addDebugObjectForFrame(line(new Vector3f(0, 0, 0), new Vector3f(1, 0, 0), RED));
        addDebugObjectForFrame(line(new Vector3f(0, 0, 0), new Vector3f(0, 1, 0), GREEN));
        addDebugObjectForFrame(line(new Vector3f(0, 0, 0), new Vector3f(0, 0, 1), BLUE));
    }

    @Override
    public void saveSettings()
    {
        SettingsLoader.saveToJsonFile(TestRegistries.SETTING, TEST_SETTINGS);
    }

    @Override
    public void cleanup()
    {
    }

    public static Key key(String key)
    {
        return Key.withNamespace(NAMESPACE, key);
    }

    public static Key workshopKey(String key)
    {
        return Key.withNamespace("workshop", key);
    }
}
