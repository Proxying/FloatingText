package dev.proxying.floatingtext.config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ParticleTextConfig {

    public static final BuilderCodec<ParticleTextConfig> CODEC = BuilderCodec.builder(ParticleTextConfig.class, ParticleTextConfig::new)
            .append(new KeyedCodec<>("DefaultFont", Codec.STRING), (c, v) -> c.defaultFont = v, c -> c.defaultFont).add()
            .append(new KeyedCodec<>("DefaultSize", Codec.FLOAT), (c, v) -> c.defaultSize = v, c -> c.defaultSize).add()
            .append(new KeyedCodec<>("RefreshSeconds", Codec.FLOAT), (c, v) -> c.refreshSeconds = v, c -> c.refreshSeconds).add()
            .append(new KeyedCodec<>("ViewDistance", Codec.FLOAT), (c, v) -> c.viewDistance = v, c -> c.viewDistance).add()
            .append(new KeyedCodec<>("CharSpacing", Codec.FLOAT), (c, v) -> c.charSpacing = v, c -> c.charSpacing).add()
            .append(new KeyedCodec<>("Fonts", new ArrayCodec<>(FontDefinition.CODEC, FontDefinition[]::new)),
                    (c, v) -> c.fonts = new ArrayList<>(Arrays.asList(v)),
                    c -> c.fonts.toArray(new FontDefinition[0]))
            .add()
            .append(new KeyedCodec<>("Texts", new ArrayCodec<>(ParticleTextEntry.CODEC, ParticleTextEntry[]::new)),
                    (c, v) -> c.texts = new ArrayList<>(Arrays.asList(v)),
                    c -> c.texts.toArray(new ParticleTextEntry[0]))
            .add()
            .build();

    private String defaultFont = "OxaniumBold";
    private float defaultSize = 1.0f;
    private float refreshSeconds = 5.0f;
    private float viewDistance = 75.0f;
    private float charSpacing = 0.75f;
    private List<FontDefinition> fonts = new ArrayList<>();
    private List<ParticleTextEntry> texts = new ArrayList<>();

    public ParticleTextConfig() {
        fonts.add(new FontDefinition("OxaniumBold", 2.0f, 2.0f, "OxaniumBold"));
    }

    @Nonnull
    public String getDefaultFont() {
        return defaultFont == null || defaultFont.isBlank() ? "OxaniumBold" : defaultFont;
    }

    public float getDefaultSize() {
        return defaultSize <= 0 ? 1.0f : defaultSize;
    }

    public float getRefreshSeconds() {
        return refreshSeconds <= 0.0f ? 5.0f : refreshSeconds;
    }

    public float getViewDistance() {
        return viewDistance <= 0.0f ? 75.0f : viewDistance;
    }

    public float getCharSpacing() {
        if (charSpacing <= 0.0f) {
            return 0.75f;
        }
        return charSpacing < 0.75f ? 0.75f : charSpacing;
    }

    @Nonnull
    public List<FontDefinition> getFonts() {
        return fonts == null ? new ArrayList<>() : fonts;
    }

    @Nonnull
    public List<ParticleTextEntry> getTexts() {
        return texts == null ? new ArrayList<>() : texts;
    }

    public void addText(@Nonnull ParticleTextEntry entry) {
        if (texts == null) {
            texts = new ArrayList<>();
        }
        texts.add(entry);
    }
}
