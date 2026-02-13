package dev.proxying.floatingtext.system;

import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.PersistentModel;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.proxying.floatingtext.FloatingTextPlugin;
import dev.proxying.floatingtext.component.FloatingTextComponent;
import dev.proxying.floatingtext.config.FontDefinition;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public class FloatingTextSystem extends EntityTickingSystem<EntityStore> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Query<EntityStore> QUERY = Query.and(
            FloatingTextComponent.getComponentType(),
            TransformComponent.getComponentType()
    );

    @Override
    @Nullable
    public Query<EntityStore> getQuery() {
        return QUERY;
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        FloatingTextComponent textComponent = chunk.getComponent(index, FloatingTextComponent.getComponentType());
        TransformComponent transform = chunk.getComponent(index, TransformComponent.getComponentType());
        if (textComponent == null || transform == null) {
            return;
        }

        if (textComponent.isEdited()) {
            textComponent.setEdited(false);
            rebuildText(textComponent, transform, store, commandBuffer);
            return;
        }

        if (textComponent.isMoved()) {
            textComponent.setMoved(false);
            moveText(textComponent, transform, store, commandBuffer);
        }
    }

    private void rebuildText(@Nonnull FloatingTextComponent textComponent,
                             @Nonnull TransformComponent transform,
                             @Nonnull Store<EntityStore> store,
                             @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        World world = store.getExternalData().getWorld();

        for (UUID id : textComponent.getGlyphEntities()) {
            Ref<EntityStore> ref = world.getEntityRef(id);
            if (ref != null) {
                commandBuffer.tryRemoveEntity(ref, RemoveReason.REMOVE);
            }
        }
        textComponent.clearGlyphEntities();

        if (!textComponent.isVisible()) {
            return;
        }

        String text = textComponent.getText();
        if (text == null || text.isEmpty()) {
            return;
        }

        FontDefinition font = FloatingTextPlugin.getInstance().getModelFontDefinition(textComponent.getFontId());
        float charSpacing = FloatingTextPlugin.getInstance().getModelConfig().getCharSpacing();
        float charWidth = font.getCharWidth() * textComponent.getSize() * charSpacing;
        float charHeight = font.getCharHeight() * textComponent.getSize();

        String[] lines = text.split("\\n", -1);
        int lineIndex = 0;
        for (String line : lines) {
            int lineLength = line.length();
            int textPos = 0;
            for (int i = 0; i < lineLength; i++) {
                char c = line.charAt(i);
                if (c == ' ') {
                    textPos++;
                    continue;
                }
                String modelId = font.getModelAssetPrefix() + "_U" + String.format("%04X", (int) c);
                ModelAsset modelAsset = ModelAsset.getAssetMap().getAsset(modelId);
                if (modelAsset == null) {
                    LOGGER.at(Level.WARNING).log("Missing glyph model '%s' for font '%s'", modelId, font.getId());
                    textPos++;
                    continue;
                }

                Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();
                holder.addComponent(TransformComponent.getComponentType(),
                        computeGlyphTransform(transform, lineIndex, textPos, lineLength, charWidth, charHeight));
                holder.addComponent(NetworkId.getComponentType(), new NetworkId(store.getExternalData().takeNextNetworkId()));
                holder.ensureComponent(UUIDComponent.getComponentType());
                holder.addComponent(Intangible.getComponentType(), Intangible.INSTANCE);

                Model model = new Model(
                        modelAsset.getId(),
                        textComponent.getSize(),
                        modelAsset.generateRandomAttachmentIds(),
                        modelAsset.getDefaultAttachments(),
                        modelAsset.getBoundingBox(),
                        modelAsset.getModel(),
                        modelAsset.getTexture(),
                        modelAsset.getGradientSet(),
                        modelAsset.getGradientId(),
                        modelAsset.getEyeHeight(),
                        modelAsset.getCrouchOffset(),
                        modelAsset.getAnimationSetMap(),
                        modelAsset.getCamera(),
                        modelAsset.getLight(),
                        modelAsset.getParticles(),
                        modelAsset.getTrails(),
                        modelAsset.getPhysicsValues(),
                        modelAsset.getDetailBoxes(),
                        modelAsset.getPhobia(),
                        modelAsset.getPhobiaModelAssetId()
                );
                holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(model));
                holder.addComponent(PersistentModel.getComponentType(), new PersistentModel(model.toReference()));

                commandBuffer.addEntity(holder, AddReason.SPAWN);
                UUID uuid = holder.getComponent(UUIDComponent.getComponentType()).getUuid();
                textComponent.addGlyphEntity(uuid);
                textPos++;
            }
            lineIndex++;
        }
    }

    private void moveText(@Nonnull FloatingTextComponent textComponent,
                          @Nonnull TransformComponent transform,
                          @Nonnull Store<EntityStore> store,
                          @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        List<UUID> glyphs = textComponent.getGlyphEntities();
        if (glyphs.isEmpty()) {
            return;
        }

        FontDefinition font = FloatingTextPlugin.getInstance().getModelFontDefinition(textComponent.getFontId());
        float charSpacing = FloatingTextPlugin.getInstance().getModelConfig().getCharSpacing();
        float charWidth = font.getCharWidth() * textComponent.getSize() * charSpacing;
        float charHeight = font.getCharHeight() * textComponent.getSize();

        String text = textComponent.getText();
        if (text == null || text.isEmpty()) {
            return;
        }

        String[] lines = text.split("\\n", -1);
        int glyphIndex = 0;
        int lineIndex = 0;
        for (String line : lines) {
            int lineLength = line.length();
            int textPos = 0;
            for (int i = 0; i < lineLength; i++) {
                char c = line.charAt(i);
                if (c == ' ') {
                    textPos++;
                    continue;
                }
                if (glyphIndex >= glyphs.size()) {
                    return;
                }
                UUID uuid = glyphs.get(glyphIndex);
                Ref<EntityStore> ref = store.getExternalData().getRefFromUUID(uuid);
                if (ref != null) {
                    commandBuffer.putComponent(ref, TransformComponent.getComponentType(),
                            computeGlyphTransform(transform, lineIndex, textPos, lineLength, charWidth, charHeight));
                }
                glyphIndex++;
                textPos++;
            }
            lineIndex++;
        }
    }

    private TransformComponent computeGlyphTransform(@Nonnull TransformComponent base,
                                                     int linePos,
                                                     int textPos,
                                                     int lineLength,
                                                     float charWidth,
                                                     float charHeight) {
        Vector3d basePos = new Vector3d(base.getPosition());
        Vector3f baseRot = new Vector3f(base.getRotation());

        Vector3d right = new Vector3d(1, 0, 0).rotateY(baseRot.getYaw());
        double lineOffset = -lineLength / 2.0 * charWidth + textPos * charWidth;
        Vector3d offset = right.scale(lineOffset);

        Vector3d down = new Vector3d(0, -1, 0).rotateX(baseRot.getPitch()).scale(linePos * charHeight);
        Vector3d pos = basePos.add(offset).add(down);

        return new TransformComponent(pos, baseRot);
    }
}
