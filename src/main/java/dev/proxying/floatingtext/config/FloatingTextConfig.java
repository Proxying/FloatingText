package dev.proxying.floatingtext.config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FloatingTextConfig {

    public static final BuilderCodec<FloatingTextConfig> CODEC = BuilderCodec.builder(FloatingTextConfig.class, FloatingTextConfig::new)
            .append(new KeyedCodec<>("DefaultFont", Codec.STRING), (c, v) -> c.defaultFont = v, c -> c.defaultFont).add()
            .append(new KeyedCodec<>("DefaultSize", Codec.FLOAT), (c, v) -> c.defaultSize = v, c -> c.defaultSize).add()
            .append(new KeyedCodec<>("CharSpacing", Codec.FLOAT), (c, v) -> c.charSpacing = v, c -> c.charSpacing).add()
            .append(new KeyedCodec<>("Fonts", new ArrayCodec<>(FontDefinition.CODEC, FontDefinition[]::new)),
                    (c, v) -> c.fonts = new ArrayList<>(Arrays.asList(v)),
                    c -> c.fonts.toArray(new FontDefinition[0]))
            .add()
            .append(new KeyedCodec<>("Texts", new ArrayCodec<>(FloatingTextEntry.CODEC, FloatingTextEntry[]::new)),
                    (c, v) -> c.texts = new ArrayList<>(Arrays.asList(v)),
                    c -> c.texts.toArray(new FloatingTextEntry[0]))
            .add()
            .build();

    private String defaultFont = "OxaniumBold";
    private float defaultSize = 1.0f;
    private float charSpacing = 0.25f;
    private List<FontDefinition> fonts = new ArrayList<>();
    private List<FloatingTextEntry> texts = new ArrayList<>();

    public FloatingTextConfig() {
        fonts.add(new FontDefinition("OxaniumBold", 2.0f, 2.0f, "OxaniumBold"));
        fonts.add(new FontDefinition("LobbySans", 2.0f, 2.0f, "LobbySans"));
    }

    @Nonnull
    public String getDefaultFont() {
        return defaultFont == null || defaultFont.isBlank() ? "OxaniumBold" : defaultFont;
    }

    public float getDefaultSize() {
        return defaultSize <= 0 ? 1.0f : defaultSize;
    }

    public float getCharSpacing() {
        return charSpacing <= 0.0f ? 0.25f : charSpacing;
    }

    @Nonnull
    public List<FontDefinition> getFonts() {
        return fonts == null ? new ArrayList<>() : fonts;
    }

    @Nonnull
    public List<FloatingTextEntry> getTexts() {
        return texts == null ? new ArrayList<>() : texts;
    }

    public void addText(@Nonnull FloatingTextEntry entry) {
        if (texts == null) {
            texts = new ArrayList<>();
        }
        texts.add(entry);
    }
}
