package steve6472.flare.util;

/**
 * Created by steve6472
 * Date: 11/17/2026
 * Project: Flare <br>
 *
 */
public class DoubleUtil
{
    public static final double EPSILON = 0.00001;

    public static boolean equals(double d1, double d2, double epsilon)
    {
        return Math.abs(d1 - d2) < epsilon;
    }

    /// Uses default [DoubleUtil#EPSILON] to compare
    public static boolean equals(double d1, double d2)
    {
        return equals(d1, d2, EPSILON);
    }

    public static boolean greaterOrEquals(double d1, double d2, double epsilon)
    {
        return d1 > d2 || equals(d1, d2, epsilon);
    }

    /// Uses default [DoubleUtil#EPSILON] to compare
    public static boolean greaterOrEquals(double d1, double d2)
    {
        return d1 > d2 || equals(d1, d2);
    }
}
