package steve6472.flare.assets.model.animation.keyframe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Created by steve6472
 * Date: 9/1/2026
 * Project: Flare <br>
 *
 */
public record ParticleFrame(List<Entry> values) implements Keyframe
{
    public static final MapCodec<ParticleFrame> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Entry.CODEC.listOf().fieldOf("values").forGetter(ParticleFrame::values)
    ).apply(instance, ParticleFrame::new));

    public record Entry(String effect, String locator, String script) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("effect").forGetter(Entry::effect),
            Codec.STRING.fieldOf("locator").forGetter(Entry::locator),
            Codec.STRING.fieldOf("script").forGetter(Entry::script)
        ).apply(instance, Entry::new));
    }

    @Override
    public MapCodec<? extends Keyframe> codec()
    {
        return CODEC;
    }
}
