package dev.proxying.floatingtext.config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import javax.annotation.Nonnull;

public class FontDefinition {

    public static final BuilderCodec<FontDefinition> CODEC = BuilderCodec.builder(FontDefinition.class, FontDefinition::new)
            .append(new KeyedCodec<>("Id", Codec.STRING), (c, v) -> c.id = v, c -> c.id).add()
            .append(new KeyedCodec<>("CharWidth", Codec.FLOAT), (c, v) -> c.charWidth = v, c -> c.charWidth).add()
            .append(new KeyedCodec<>("CharHeight", Codec.FLOAT), (c, v) -> c.charHeight = v, c -> c.charHeight).add()
            .append(new KeyedCodec<>("ModelPrefix", Codec.STRING), (c, v) -> c.modelPrefix = v, c -> c.modelPrefix).add()
            .build();

    private String id = "";
    private float charWidth = 2.0f;
    private float charHeight = 2.0f;
    private String modelPrefix = "";

    public FontDefinition() {
    }

    public FontDefinition(String id, float charWidth, float charHeight, String modelPrefix) {
        this.id = id;
        this.charWidth = charWidth;
        this.charHeight = charHeight;
        this.modelPrefix = modelPrefix;
    }

    @Nonnull
    public String getId() {
        return id == null ? "" : id;
    }

    public float getCharWidth() {
        return charWidth;
    }

    public float getCharHeight() {
        return charHeight;
    }

    @Nonnull
    public String getModelPrefix() {
        return modelPrefix == null || modelPrefix.isBlank() ? getId() : modelPrefix;
    }

    @Nonnull
    public String getModelAssetPrefix() {
        String prefix = getModelPrefix();
        if (prefix.contains("/") || prefix.contains("\\")) {
            return prefix;
        }
        return "FloatingText/" + getId() + "/" + prefix;
    }
}
