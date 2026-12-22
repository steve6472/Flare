package steve6472.flare;

import steve6472.core.module.ModulePart;
import steve6472.flare.assets.TextureSampler;
import steve6472.flare.assets.atlas.Atlas;
import steve6472.flare.assets.model.LoadedModel;
import steve6472.flare.registry.FlareRegistries;
import steve6472.flare.ui.font.FontEntry;
import steve6472.flare.ui.font.style.FontStyleEntry;

/**
 * Created by steve6472
 * Date: 7/16/2025
 * Project: Flare <br>
 */
public interface FlareParts
{
    ModulePart<Atlas> ATLAS = new ModulePart<>(FlareRegistries.ATLAS, "Atlas", "atlas");
    ModulePart<TextureSampler> TEXTURES = new ModulePart<>(FlareRegistries.SAMPLER, "Textures", "textures");

    ModulePart<LoadedModel> MODEL = new ModulePart<>(FlareRegistries.LOADED_MODEL, "Model", "model");

    ModulePart<FontEntry> FONT = new ModulePart<>(FlareRegistries.FONT, "Font", "font/fonts");
    ModulePart<FontStyleEntry> STYLE = new ModulePart<>(FlareRegistries.FONT_STYLE, "Font Style", "font/styles");
}
