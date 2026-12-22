package steve6472.flare.assets.model.animation;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import steve6472.core.registry.Holder;
import steve6472.flare.assets.model.Model;
import steve6472.flare.assets.model.ModelBone;
import steve6472.flare.assets.model.ModelBoneDebug;

import java.io.*;
import java.util.*;

/**
 * Created by steve6472
 * Date: 11/3/2026
 * Project: Flare <br>
 *
 */
public class CurveDebug
{
    public static final boolean ENABLE_CURVE_DEBUG = false;

    public enum Axis
    {
        X, Y, Z
    }

    public static final class ElementXYZ
    {
        private final CurvesData.LineStrip x;
        private final CurvesData.LineStrip y;
        private final CurvesData.LineStrip z;
        public int lastEntryForTime;

        public ElementXYZ(CurvesData.LineStrip x, CurvesData.LineStrip y, CurvesData.LineStrip z)
        {
            this.x = x;
            this.y = y;
            this.z = z;
            lastEntryForTime = -1;
        }

        public ElementXYZ(String name)
        {
            this(
                new CurvesData.LineStrip("X " + name, new ArrayList<>()),
                new CurvesData.LineStrip("Y " + name, new ArrayList<>()),
                new CurvesData.LineStrip("Z " + name, new ArrayList<>())
            );
        }

        public CurvesData.LineStrip get(Axis axis)
        {
            return switch (axis)
            {
                case X -> x;
                case Y -> y;
                case Z -> z;
            };
        }
    }

    private static Map<UUID, Map<String, ElementXYZ>> data3d = new HashMap<>();
    private static Map<String, CurvesData.LineStrip> data1d = new HashMap<>();

    public static boolean gather = false;
    private static double time = 0;
    private static int index = 0;
    private static Holder<Model> model;
    private static UUID uuid;
    private static String debugName;

    private static List<CurvesData.ExtraDataEntry> preDataMajor = new ArrayList<>();
    private static List<CurvesData.ExtraDataEntry> preDataMinor = new ArrayList<>();

    private CurveDebug() {}

    public static void addMajorToNextPoint(CurvesData.ExtraDataEntry data)
    {
        preDataMajor.add(data);
    }

    public static void addMinorToNextPoint(CurvesData.ExtraDataEntry data)
    {
        preDataMinor.add(data);
    }

    public static void update(double time, Holder<Model> model)
    {
        CurveDebug.time = time;
        CurveDebug.model = model;
    }

    public static void setPart(UUID uuid, String debugName)
    {
        CurveDebug.uuid = uuid;
        CurveDebug.debugName = debugName;
    }

    private static List<CurvesData.ExtraDataEntry> mergeWithPreData(List<CurvesData.ExtraDataEntry> list, CurvesData.ExtraDataEntry... extraEntries)
    {
        List<CurvesData.ExtraDataEntry> extraEntries1 = new ArrayList<>(List.of(extraEntries));
        extraEntries1.addAll(list);
        list.clear();
        return extraEntries1;
    }

    private static ElementXYZ makeNew(UUID uuid, String name)
    {
        ModelBone bone = model.value().getBone(uuid);
        if (bone instanceof ModelBoneDebug debug)
        {
            return new ElementXYZ("[" + name + "] " + debug.name());
        } else
        {
            return new ElementXYZ("[" + name + "] unnamed");
        }
    }

    public static ElementXYZ get3d(UUID uuid, String name)
    {
        return data3d.computeIfAbsent(uuid, _ -> new HashMap<>()).computeIfAbsent(name, _ -> makeNew(uuid, name));
    }

    public static List<CurvesData.Point> get1d(String name)
    {
        return data1d.computeIfAbsent(name, n -> new CurvesData.LineStrip(n, new ArrayList<>())).points();
    }

    private static void addXYZ(double x, double y, double z, int color, List<CurvesData.ExtraDataEntry> major, List<CurvesData.ExtraDataEntry> minor)
    {
        minor.add(new CurvesData.ExtraDataEntry("Index", "" + index,  0));

        get3d(uuid, debugName)
            .get(Axis.X)
            .points()
            .add(new CurvesData.Point(time, x, color, major, minor));

        get3d(uuid, debugName)
            .get(Axis.Y)
            .points()
            .add(new CurvesData.Point(time, y, color, major, minor));

        get3d(uuid, debugName)
            .get(Axis.Z)
            .points()
            .add(new CurvesData.Point(time, z, color, major, minor));

        index++;
    }

    public static void addLerp(double x, double y, double z, CurvesData.ExtraDataEntry... extraEntries)
    {
        List<CurvesData.ExtraDataEntry> major = mergeWithPreData(preDataMajor, extraEntries);
        addXYZ(x, y, z, CurvesData.LineColor.LERP.color, major, new ArrayList<>(preDataMinor));
        preDataMinor.clear();
    }

    public static void addSmooth(double x, double y, double z, CurvesData.ExtraDataEntry... extraEntries)
    {
        List<CurvesData.ExtraDataEntry> major = mergeWithPreData(preDataMajor, extraEntries);
        addXYZ(x, y, z, CurvesData.LineColor.SMOOTH.color, major, new ArrayList<>(preDataMinor));
        preDataMinor.clear();
    }

    public static void addBezier(double x, double y, double z, CurvesData.ExtraDataEntry... extraEntries)
    {
        List<CurvesData.ExtraDataEntry> major = mergeWithPreData(preDataMajor, extraEntries);
        addXYZ(x, y, z, CurvesData.LineColor.BEZIER.color, major, new ArrayList<>(preDataMinor));
        preDataMinor.clear();
    }

    public static void addStep(double x, double y, double z, CurvesData.ExtraDataEntry... extraEntries)
    {
        List<CurvesData.ExtraDataEntry> major = mergeWithPreData(preDataMajor, extraEntries);
        addXYZ(x, y, z, CurvesData.LineColor.STEP.color, major, new ArrayList<>(preDataMinor));
        preDataMinor.clear();
    }

    public static void addEnd(double x, double y, double z, CurvesData.ExtraDataEntry... extraEntries)
    {
        List<CurvesData.ExtraDataEntry> major = mergeWithPreData(preDataMajor, extraEntries);
        addXYZ(x, y, z, CurvesData.LineColor.END.color, major, new ArrayList<>(preDataMinor));
        preDataMinor.clear();
    }

    public static void gather()
    {
        if (!gather)
        {
            data3d.clear();
            index = 0;
            gather = true;
            return;
        }

        File file = new File("curve.json");
        try
        {
            if (file.exists())
                file.delete();
            file.createNewFile();
            FileWriter writer = new FileWriter(file);

            List<CurvesData.LineStrip> strips = new ArrayList<>();
            data3d.forEach((_, m) -> m.forEach((_, e) ->
            {
                strips.add(e.x);
                strips.add(e.y);
                strips.add(e.z);
            }));

            data1d.forEach((_, s) -> strips.add(s));

            DataResult<JsonElement> jsonElementDataResult = CurvesData.CODEC.encodeStart(JsonOps.INSTANCE, new CurvesData(strips));
            JsonElement orThrow = jsonElementDataResult.getOrThrow();
            writer.write(orThrow.toString());

            writer.close();
        } catch (IOException e)
        {
            throw new RuntimeException(e);
        }

        try
        {
            Runtime.getRuntime().exec("""
                C:\\storage\\Java\\23\\bin\\java.exe "-javaagent:C:\\Program Files\\JetBrains\\IntelliJ IDEA Community Edition 2023.3.4\\lib\\idea_rt.jar=52256" -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -classpath C:\\storage\\Planetoid\\target\\classes;C:\\Users\\Steve\\.m2\\repository\\steve6472\\SteveCore\\1.0-SNAPSHOT\\SteveCore-1.0-SNAPSHOT.jar;C:\\Users\\Steve\\.m2\\repository\\com\\mojang\\datafixerupper\\8.0.16\\datafixerupper-8.0.16.jar;C:\\Users\\Steve\\.m2\\repository\\com\\google\\code\\gson\\gson\\2.10.1\\gson-2.10.1.jar;C:\\Users\\Steve\\.m2\\repository\\com\\google\\guava\\guava\\32.1.2-jre\\guava-32.1.2-jre.jar;C:\\Users\\Steve\\.m2\\repository\\com\\google\\guava\\failureaccess\\1.0.1\\failureaccess-1.0.1.jar;C:\\Users\\Steve\\.m2\\repository\\com\\google\\guava\\listenablefuture\\9999.0-empty-to-avoid-conflict-with-guava\\listenablefuture-9999.0-empty-to-avoid-conflict-with-guava.jar;C:\\Users\\Steve\\.m2\\repository\\org\\checkerframework\\checker-qual\\3.33.0\\checker-qual-3.33.0.jar;C:\\Users\\Steve\\.m2\\repository\\com\\google\\errorprone\\error_prone_annotations\\2.18.0\\error_prone_annotations-2.18.0.jar;C:\\Users\\Steve\\.m2\\repository\\com\\google\\j2objc\\j2objc-annotations\\2.8\\j2objc-annotations-2.8.jar;C:\\Users\\Steve\\.m2\\repository\\it\\unimi\\dsi\\fastutil\\8.5.12\\fastutil-8.5.12.jar;C:\\Users\\Steve\\.m2\\repository\\com\\google\\code\\findbugs\\jsr305\\3.0.2\\jsr305-3.0.2.jar;C:\\Users\\Steve\\.m2\\repository\\org\\slf4j\\slf4j-api\\2.0.9\\slf4j-api-2.0.9.jar;C:\\Users\\Steve\\.m2\\repository\\org\\joml\\joml\\1.10.8\\joml-1.10.8.jar;C:\\Users\\Steve\\.m2\\repository\\org\\jetbrains\\annotations\\24.0.0\\annotations-24.0.0.jar;C:\\Users\\Steve\\.m2\\repository\\io\\netty\\netty-buffer\\4.1.118.Final\\netty-buffer-4.1.118.Final.jar;C:\\Users\\Steve\\.m2\\repository\\io\\netty\\netty-common\\4.1.118.Final\\netty-common-4.1.118.Final.jar;C:\\Users\\Steve\\.m2\\repository\\com\\badlogicgames\\ashley\\ashley\\1.7.4\\ashley-1.7.4.jar;C:\\Users\\Steve\\.m2\\repository\\com\\badlogicgames\\gdx\\gdx\\1.9.9\\gdx-1.9.9.jar;C:\\Users\\Steve\\.m2\\repository\\io\\github\\spair\\imgui-java-app\\1.86.11\\imgui-java-app-1.86.11.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl\\3.3.3\\lwjgl-3.3.3.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-glfw\\3.3.3\\lwjgl-glfw-3.3.3.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-opengl\\3.3.3\\lwjgl-opengl-3.3.3.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl\\3.3.3\\lwjgl-3.3.3-natives-linux.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-glfw\\3.3.3\\lwjgl-glfw-3.3.3-natives-linux.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-opengl\\3.3.3\\lwjgl-opengl-3.3.3-natives-linux.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl\\3.3.3\\lwjgl-3.3.3-natives-windows.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-glfw\\3.3.3\\lwjgl-glfw-3.3.3-natives-windows.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-opengl\\3.3.3\\lwjgl-opengl-3.3.3-natives-windows.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl\\3.3.3\\lwjgl-3.3.3-natives-macos.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-glfw\\3.3.3\\lwjgl-glfw-3.3.3-natives-macos.jar;C:\\Users\\Steve\\.m2\\repository\\org\\lwjgl\\lwjgl-opengl\\3.3.3\\lwjgl-opengl-3.3.3-natives-macos.jar;C:\\Users\\Steve\\.m2\\repository\\io\\github\\spair\\imgui-java-binding\\1.86.11\\imgui-java-binding-1.86.11.jar;C:\\Users\\Steve\\.m2\\repository\\io\\github\\spair\\imgui-java-lwjgl3\\1.86.11\\imgui-java-lwjgl3-1.86.11.jar;C:\\Users\\Steve\\.m2\\repository\\org\\jetbrains\\annotations-java5\\24.0.1\\annotations-java5-24.0.1.jar;C:\\Users\\Steve\\.m2\\repository\\kuusisto\\TinySound\\1.0-SNAPSHOT\\TinySound-1.0-SNAPSHOT.jar;C:\\Users\\Steve\\.m2\\repository\\com\\github\\Fylipp\\easy-events\\v1.1.0\\easy-events-v1.1.0.jar;C:\\Users\\Steve\\.m2\\repository\\junit\\junit\\4.10\\junit-4.10.jar;C:\\Users\\Steve\\.m2\\repository\\org\\hamcrest\\hamcrest-core\\1.1\\hamcrest-core-1.1.jar;C:\\Users\\Steve\\.m2\\repository\\org\\joml\\joml2-records\\1.0.0-SNAPSHOT\\joml2-records-1.0.0-20261111.140947-135.jar steve6472.projects.curvedisplay.CurveDisplay""");
        } catch (IOException e)
        {
            throw new RuntimeException(e);
        }

        System.exit(0);
    }
}
