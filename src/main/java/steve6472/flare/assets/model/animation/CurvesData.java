package steve6472.flare.assets.model.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.*;

/**
 * Created by steve6472
 * Date: 11/11/2026
 * Project: Planetoid <br>
 *
 */
public record CurvesData(List<LineStrip> lineStrips)
{
    public static final Codec<CurvesData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        LineStrip.CODEC.listOf().fieldOf("strips").forGetter(CurvesData::lineStrips)
    ).apply(instance, CurvesData::new));

    public CurvesData
    {
        Set<String> foundNames = new HashSet<>();
        for (LineStrip lineStrip : lineStrips)
        {
            if (foundNames.contains(lineStrip.stripName()))
            {
                throw new RuntimeException("Found duplicate names!");
            }
            foundNames.add(lineStrip.stripName());
        }
    }

    public record LineStrip(String stripName, List<Point> points)
    {
        public static final Codec<LineStrip> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("strip_name").forGetter(LineStrip::stripName),
            Point.CODEC.listOf().fieldOf("points").forGetter(LineStrip::points)
        ).apply(instance, LineStrip::new));

        public LineStrip
        {
            List<Point> pointsCopy = new ArrayList<>(points);
            pointsCopy.sort(Comparator.comparingDouble(a -> a.time));
            points = pointsCopy;
        }
    }

    public record Point(double time, double value, int lineColor, List<ExtraDataEntry> extraMajor, List<ExtraDataEntry> extraMinor)
    {
        public static final Codec<Point> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("time").forGetter(Point::time),
            Codec.DOUBLE.fieldOf("value").forGetter(Point::value),
            Codec.INT.fieldOf("line_color").forGetter(Point::lineColor),
            ExtraDataEntry.CODEC.listOf().optionalFieldOf("extra_major", List.of()).forGetter(Point::extraMajor),
            ExtraDataEntry.CODEC.listOf().optionalFieldOf("extra_minor", List.of()).forGetter(Point::extraMinor)
        ).apply(instance, Point::new));
    }

    public record ExtraDataEntry(String valueName, String value, int valueColor)
    {
        public static final Codec<ExtraDataEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("value_name").forGetter(ExtraDataEntry::valueName),
            Codec.STRING.fieldOf("value").forGetter(ExtraDataEntry::value),
            Codec.INT.fieldOf("value_color").forGetter(ExtraDataEntry::valueColor)
        ).apply(instance, ExtraDataEntry::new));
    }

    public enum LineColor
    {
        LERP(0xff50ff50),
        SMOOTH(0xff5050ff),
        BEZIER(0xffff5050),
        STEP(0xffff00ff),
        END(0xffffff50);

        public final int color;

        LineColor(int color)
        {
            this.color = color;
        }
    }
}
