package dev.proxying.floatingtext.component;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FloatingTextComponent implements Component<EntityStore> {

    public static final BuilderCodec<FloatingTextComponent> CODEC = BuilderCodec.builder(FloatingTextComponent.class, FloatingTextComponent::new)
            .append(new KeyedCodec<>("Id", Codec.STRING), (c, v) -> c.id = v, c -> c.id).add()
            .append(new KeyedCodec<>("Text", Codec.STRING), (c, v) -> c.text = v, c -> c.text).add()
            .append(new KeyedCodec<>("Font", Codec.STRING), (c, v) -> c.fontId = v, c -> c.fontId).add()
            .append(new KeyedCodec<>("Size", Codec.FLOAT), (c, v) -> c.size = v, c -> c.size).add()
            .append(new KeyedCodec<>("Visible", Codec.BOOLEAN), (c, v) -> c.visible = v, c -> c.visible).add()
            .build();

    private static ComponentType<EntityStore, FloatingTextComponent> TYPE;

    private String id;
    private String text;
    private String fontId;
    private float size = 1.0f;
    private boolean visible = true;
    private boolean edited = true;
    private boolean moved = false;
    private final List<UUID> glyphEntities = new ArrayList<>();

    public static void init(@Nonnull ComponentType<EntityStore, FloatingTextComponent> type) {
        TYPE = type;
    }

    public static ComponentType<EntityStore, FloatingTextComponent> getComponentType() {
        return TYPE;
    }

    public FloatingTextComponent() {
        this.edited = true;
    }

    public FloatingTextComponent(String id, String text, String fontId, float size) {
        this.id = id;
        this.text = text;
        this.fontId = fontId;
        this.size = size;
        this.edited = true;
    }

    public String getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
        this.edited = true;
    }

    public String getFontId() {
        return fontId;
    }

    public void setFontId(String fontId) {
        this.fontId = fontId;
        this.edited = true;
    }

    public float getSize() {
        return size;
    }

    public void setSize(float size) {
        this.size = size;
        this.edited = true;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
        this.edited = true;
    }

    public boolean isEdited() {
        return edited;
    }

    public void setEdited(boolean edited) {
        this.edited = edited;
    }

    public boolean isMoved() {
        return moved;
    }

    public void setMoved(boolean moved) {
        this.moved = moved;
    }

    public List<UUID> getGlyphEntities() {
        return glyphEntities;
    }

    public void clearGlyphEntities() {
        glyphEntities.clear();
    }

    public void addGlyphEntity(UUID uuid) {
        glyphEntities.add(uuid);
    }

    @Override
    @Nonnull
    public Component<EntityStore> clone() {
        FloatingTextComponent copy = new FloatingTextComponent(id, text, fontId, size);
        copy.visible = visible;
        return copy;
    }
}
