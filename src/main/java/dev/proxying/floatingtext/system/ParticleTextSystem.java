package dev.proxying.floatingtext.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.spatial.SpatialResource;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.asset.type.particle.config.ParticleSystem;
import com.hypixel.hytale.server.core.modules.entity.EntityModule;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.proxying.floatingtext.FloatingTextPlugin;
import dev.proxying.floatingtext.component.ParticleTextComponent;
import dev.proxying.floatingtext.config.FontDefinition;
import it.unimi.dsi.fastutil.objects.ObjectList;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.logging.Level;

public class ParticleTextSystem extends EntityTickingSystem<EntityStore> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Query<EntityStore> QUERY = Query.and(
            ParticleTextComponent.getComponentType(),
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
        ParticleTextComponent textComponent = chunk.getComponent(index, ParticleTextComponent.getComponentType());
        TransformComponent transform = chunk.getComponent(index, TransformComponent.getComponentType());
        if (textComponent == null || transform == null) {
            return;
        }

        boolean needsRespawn = false;
        if (textComponent.isEdited()) {
            textComponent.setEdited(false);
            needsRespawn = true;
        }
        if (textComponent.isMoved()) {
            textComponent.setMoved(false);
            needsRespawn = true;
        }

        float refreshSeconds = FloatingTextPlugin.getInstance().getParticleConfig().getRefreshSeconds();
        if (!needsRespawn && textComponent.advanceAndCheckRespawn(dt, refreshSeconds)) {
            needsRespawn = true;
        }

        if (needsRespawn) {
            textComponent.resetSpawnTimer();
            spawnParticles(textComponent, transform, store);
        }
    }

    private void spawnParticles(@Nonnull ParticleTextComponent textComponent,
                                @Nonnull TransformComponent transform,
                                @Nonnull Store<EntityStore> store) {
        if (!textComponent.isVisible()) {
            return;
        }

        String text = textComponent.getText();
        if (text == null || text.isEmpty()) {
            return;
        }

        FontDefinition font = FloatingTextPlugin.getInstance().getParticleFontDefinition(textComponent.getFontId());
        float charSpacing = FloatingTextPlugin.getInstance().getParticleConfig().getCharSpacing();
        float charWidth = font.getCharWidth() * textComponent.getSize() * charSpacing;
        float charHeight = font.getCharHeight() * textComponent.getSize();

        Vector3d basePos = new Vector3d(transform.getPosition());
        Vector3f baseRot = new Vector3f(transform.getRotation());

        float viewDistance = FloatingTextPlugin.getInstance().getParticleConfig().getViewDistance();
        ObjectList<Ref<EntityStore>> playerRefs = collectPlayers(store, basePos, viewDistance);
        if (playerRefs.isEmpty()) {
            return;
        }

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
                String particleId = "FloatingText_" + font.getId() + "_U" + String.format("%04X", (int) c);
                ParticleSystem system = ParticleSystem.getAssetMap().getAsset(particleId);
                if (system == null) {
                    LOGGER.at(Level.WARNING).log("Missing particle system '%s' for font '%s'", particleId, font.getId());
                    textPos++;
                    continue;
                }

                Vector3d pos = computeGlyphPosition(basePos, baseRot, lineIndex, textPos, lineLength, charWidth, charHeight);
                ParticleUtil.spawnParticleEffect(
                        particleId,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        baseRot.getYaw(),
                        baseRot.getPitch(),
                        baseRot.getRoll(),
                        textComponent.getSize(),
                        null,
                        null,
                        playerRefs,
                        store
                );
                textPos++;
            }
            lineIndex++;
        }
    }

    @Nonnull
    private ObjectList<Ref<EntityStore>> collectPlayers(@Nonnull Store<EntityStore> store,
                                                        @Nonnull Vector3d position,
                                                        float viewDistance) {
        SpatialResource<Ref<EntityStore>, EntityStore> playerSpatialResource =
                store.getResource(EntityModule.get().getPlayerSpatialResourceType());
        ObjectList<Ref<EntityStore>> playerRefs = SpatialResource.getThreadLocalReferenceList();
        playerSpatialResource.getSpatialStructure().collect(position, viewDistance, playerRefs);
        return playerRefs;
    }

    @Nonnull
    private Vector3d computeGlyphPosition(@Nonnull Vector3d basePos,
                                          @Nonnull Vector3f baseRot,
                                          int linePos,
                                          int textPos,
                                          int lineLength,
                                          float charWidth,
                                          float charHeight) {
        Vector3d right = new Vector3d(1, 0, 0).rotateY(baseRot.getYaw());
        double lineOffset = -lineLength / 2.0 * charWidth + textPos * charWidth;
        Vector3d offset = right.scale(lineOffset);

        Vector3d down = new Vector3d(0, -1, 0).rotateX(baseRot.getPitch()).scale(linePos * charHeight);
        return new Vector3d(basePos).add(offset).add(down);
    }
}
