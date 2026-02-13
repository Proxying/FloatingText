package dev.proxying.floatingtext.config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;

public class FloatingTextEntry {

    public static final BuilderCodec<FloatingTextEntry> CODEC = BuilderCodec.builder(FloatingTextEntry.class, FloatingTextEntry::new)
            .append(new KeyedCodec<>("Id", Codec.STRING), (c, v) -> c.id = v, c -> c.id).add()
            .append(new KeyedCodec<>("World", Codec.STRING), (c, v) -> c.world = v, c -> c.world).add()
            .append(new KeyedCodec<>("Text", Codec.STRING), (c, v) -> c.text = v, c -> c.text).add()
            .append(new KeyedCodec<>("Font", Codec.STRING), (c, v) -> c.fontId = v, c -> c.fontId).add()
            .append(new KeyedCodec<>("Size", Codec.FLOAT), (c, v) -> c.size = v, c -> c.size).add()
            .append(new KeyedCodec<>("Position", Vector3d.CODEC), (c, v) -> c.position = v, c -> c.position).add()
            .append(new KeyedCodec<>("Rotation", Vector3f.ROTATION), (c, v) -> c.rotation = v, c -> c.rotation).add()
            .build();

    private String id = "";
    private String world = "";
    private String text = "";
    private String fontId = "";
    private float size = 1.0f;
    private Vector3d position = new Vector3d();
    private Vector3f rotation = new Vector3f();

    public FloatingTextEntry() {
    }

    public FloatingTextEntry(String id, String world, String text, String fontId, float size, Vector3d position, Vector3f rotation) {
        this.id = id;
        this.world = world;
        this.text = text;
        this.fontId = fontId;
        this.size = size;
        this.position = position;
        this.rotation = rotation;
    }

    public String getId() {
        return id;
    }

    public String getWorld() {
        return world;
    }

    public String getText() {
        return text;
    }

    public String getFontId() {
        return fontId;
    }

    public float getSize() {
        return size;
    }

    public Vector3d getPosition() {
        return position;
    }

    public Vector3f getRotation() {
        return rotation;
    }
}
