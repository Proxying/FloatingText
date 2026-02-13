package dev.proxying.floatingtext;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.events.AddWorldEvent;
import com.hypixel.hytale.server.core.universe.world.events.RemoveWorldEvent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.Config;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import dev.proxying.floatingtext.command.RemoveParticleTextCommand;
import dev.proxying.floatingtext.command.RemoveTextCommand;
import dev.proxying.floatingtext.command.SpawnParticleTextCommand;
import dev.proxying.floatingtext.command.SpawnTextCommand;
import dev.proxying.floatingtext.component.FloatingTextComponent;
import dev.proxying.floatingtext.component.ParticleTextComponent;
import dev.proxying.floatingtext.config.FloatingTextConfig;
import dev.proxying.floatingtext.config.FloatingTextEntry;
import dev.proxying.floatingtext.config.FontDefinition;
import dev.proxying.floatingtext.config.ParticleTextConfig;
import dev.proxying.floatingtext.config.ParticleTextEntry;
import dev.proxying.floatingtext.system.FloatingTextSystem;
import dev.proxying.floatingtext.system.ParticleTextSystem;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class FloatingTextPlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static FloatingTextPlugin INSTANCE;

    private final Config<FloatingTextConfig> modelConfig = this.withConfig("model_spawns", FloatingTextConfig.CODEC);
    private final Config<ParticleTextConfig> particleConfig = this.withConfig("particle_spawns", ParticleTextConfig.CODEC);
    private final Map<String, Ref<EntityStore>> activeModelTexts = new ConcurrentHashMap<>();
    private final Map<String, Ref<EntityStore>> activeParticleTexts = new ConcurrentHashMap<>();

    public FloatingTextPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        INSTANCE = this;
    }

    public static FloatingTextPlugin getInstance() {
        return INSTANCE;
    }

    @Override
    protected void setup() {
        migrateLegacyModelConfigIfNeeded();
        modelConfig.load().join();
        modelConfig.save().join();
        particleConfig.load().join();
        particleConfig.save().join();

        FloatingTextComponent.init(this.getEntityStoreRegistry().registerComponent(
                FloatingTextComponent.class,
                "FloatingText",
                FloatingTextComponent.CODEC
        ));
        this.getEntityStoreRegistry().registerSystem(new FloatingTextSystem());
        ParticleTextComponent.init(this.getEntityStoreRegistry().registerComponent(
                ParticleTextComponent.class,
                "ParticleText",
                ParticleTextComponent.CODEC
        ));
        this.getEntityStoreRegistry().registerSystem(new ParticleTextSystem());

        registerCommands();
        registerEvents();

        // Spawn for worlds already loaded.
        Universe.get().getWorlds().values().forEach(this::spawnForWorld);

        LOGGER.at(Level.INFO).log("[FloatingText] Setup complete. Loaded %d model entries and %d particle entries.",
                modelConfig.get().getTexts().size(),
                particleConfig.get().getTexts().size());
    }

    private void registerCommands() {
        this.getCommandRegistry().registerCommand(new SpawnTextCommand(this));
        this.getCommandRegistry().registerCommand(new RemoveTextCommand(this));
        this.getCommandRegistry().registerCommand(new SpawnParticleTextCommand(this));
        this.getCommandRegistry().registerCommand(new RemoveParticleTextCommand(this));
    }

    private void registerEvents() {
        this.getEventRegistry().registerGlobal(AddWorldEvent.class, this::onWorldAdded);
        this.getEventRegistry().registerGlobal(RemoveWorldEvent.class, this::onWorldRemoved);
    }

    private void onWorldAdded(@Nonnull AddWorldEvent event) {
        spawnForWorld(event.getWorld());
    }

    private void onWorldRemoved(@Nonnull RemoveWorldEvent event) {
        String worldName = event.getWorld().getName();
        for (FloatingTextEntry entry : modelConfig.get().getTexts()) {
            if (worldName.equalsIgnoreCase(entry.getWorld())) {
                activeModelTexts.remove(entry.getId());
            }
        }
        for (ParticleTextEntry entry : particleConfig.get().getTexts()) {
            if (worldName.equalsIgnoreCase(entry.getWorld())) {
                activeParticleTexts.remove(entry.getId());
            }
        }
    }

    private void spawnForWorld(@Nonnull World world) {
        spawnModelForWorld(world);
        spawnParticleForWorld(world);
    }

    private void spawnModelForWorld(@Nonnull World world) {
        List<FloatingTextEntry> entries = modelConfig.get().getTexts();
        if (entries.isEmpty()) {
            return;
        }
        String worldName = world.getName();
        for (FloatingTextEntry entry : entries) {
            if (!worldName.equalsIgnoreCase(entry.getWorld())) {
                continue;
            }
            if (activeModelTexts.containsKey(entry.getId())) {
                continue;
            }
            spawnModelFromEntry(world, entry);
        }
    }

    private void spawnParticleForWorld(@Nonnull World world) {
        List<ParticleTextEntry> entries = particleConfig.get().getTexts();
        if (entries.isEmpty()) {
            return;
        }
        String worldName = world.getName();
        for (ParticleTextEntry entry : entries) {
            if (!worldName.equalsIgnoreCase(entry.getWorld())) {
                continue;
            }
            if (activeParticleTexts.containsKey(entry.getId())) {
                continue;
            }
            spawnParticleFromEntry(world, entry);
        }
    }

    public void spawnModelFromEntry(@Nonnull World world, @Nonnull FloatingTextEntry entry) {
        spawnModelText(world, entry.getId(), entry.getText(), entry.getFontId(), entry.getSize(), entry.getPosition(), entry.getRotation(), false);
    }

    @Nonnull
    public String spawnModelAndPersist(@Nonnull World world, @Nonnull String text, @Nonnull String fontId, float size,
                                       @Nonnull Vector3d position, @Nonnull Vector3f rotation) {
        String id = UUID.randomUUID().toString();
        FloatingTextEntry entry = new FloatingTextEntry(id, world.getName(), text, fontId, size,
                new Vector3d(position), new Vector3f(rotation));
        modelConfig.get().addText(entry);
        modelConfig.save().join();
        spawnModelText(world, id, text, fontId, size, position, rotation, true);
        return id;
    }

    @Nullable
    public FloatingTextEntry getModelEntryById(@Nonnull String id) {
        for (FloatingTextEntry entry : modelConfig.get().getTexts()) {
            if (entry.getId().equalsIgnoreCase(id)) {
                return entry;
            }
        }
        return null;
    }

    public boolean removeModelTextById(@Nonnull String id) {
        FloatingTextEntry entry = getModelEntryById(id);
        if (entry == null) {
            return false;
        }

        modelConfig.get().getTexts().remove(entry);
        modelConfig.save().join();

        Ref<EntityStore> ref = activeModelTexts.remove(entry.getId());
        if (ref != null && ref.isValid()) {
            World world = ref.getStore().getExternalData().getWorld();
            world.execute(() -> removeModelTextEntities(ref));
        }

        return true;
    }

    private void removeModelTextEntities(@Nonnull Ref<EntityStore> ref) {
        if (!ref.isValid()) {
            return;
        }

        Store<EntityStore> store = ref.getStore();
        FloatingTextComponent component = store.getComponent(ref, FloatingTextComponent.getComponentType());
        if (component != null) {
            for (UUID uuid : component.getGlyphEntities()) {
                Ref<EntityStore> glyphRef = store.getExternalData().getRefFromUUID(uuid);
                if (glyphRef != null) {
                    store.removeEntity(glyphRef, RemoveReason.REMOVE);
                }
            }
        }

        store.removeEntity(ref, RemoveReason.REMOVE);
    }

    private void spawnModelText(@Nonnull World world, @Nonnull String id, @Nonnull String text, @Nonnull String fontId,
                                float size, @Nonnull Vector3d position, @Nonnull Vector3f rotation, boolean log) {
        world.execute(() -> {
            Store<EntityStore> store = world.getEntityStore().getStore();
            Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();

            holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(new Vector3d(position), new Vector3f(rotation)));
            holder.addComponent(NetworkId.getComponentType(), new NetworkId(store.getExternalData().takeNextNetworkId()));
            holder.ensureComponent(UUIDComponent.getComponentType());
            holder.addComponent(Intangible.getComponentType(), Intangible.INSTANCE);
            holder.addComponent(FloatingTextComponent.getComponentType(), new FloatingTextComponent(id, text, fontId, size));

            Ref<EntityStore> ref = store.addEntity(holder, AddReason.SPAWN);
            if (ref != null && ref.isValid()) {
                activeModelTexts.put(id, ref);
                if (log) {
                    LOGGER.at(Level.INFO).log("[FloatingText] Spawned model text '%s' in world '%s'", id, world.getName());
                }
            }
        });
    }

    @Nonnull
    public FontDefinition getModelFontDefinition(@Nonnull String fontId) {
        for (FontDefinition def : modelConfig.get().getFonts()) {
            if (def.getId().equalsIgnoreCase(fontId)) {
                return def;
            }
        }
        // fallback to default
        String fallback = modelConfig.get().getDefaultFont();
        for (FontDefinition def : modelConfig.get().getFonts()) {
            if (def.getId().equalsIgnoreCase(fallback)) {
                return def;
            }
        }
        return new FontDefinition(fallback, 2.0f, 2.0f, fallback);
    }

    @Nonnull
    public FontDefinition getParticleFontDefinition(@Nonnull String fontId) {
        for (FontDefinition def : particleConfig.get().getFonts()) {
            if (def.getId().equalsIgnoreCase(fontId)) {
                return def;
            }
        }
        // fallback to default
        String fallback = particleConfig.get().getDefaultFont();
        for (FontDefinition def : particleConfig.get().getFonts()) {
            if (def.getId().equalsIgnoreCase(fallback)) {
                return def;
            }
        }
        return new FontDefinition(fallback, 2.0f, 2.0f, fallback);
    }

    public void spawnParticleFromEntry(@Nonnull World world, @Nonnull ParticleTextEntry entry) {
        spawnParticleText(world, entry.getId(), entry.getText(), entry.getFontId(), entry.getSize(), entry.getPosition(), entry.getRotation(), false);
    }

    @Nonnull
    public String spawnParticleAndPersist(@Nonnull World world, @Nonnull String text, @Nonnull String fontId, float size,
                                          @Nonnull Vector3d position, @Nonnull Vector3f rotation) {
        String id = UUID.randomUUID().toString();
        ParticleTextEntry entry = new ParticleTextEntry(id, world.getName(), text, fontId, size,
                new Vector3d(position), new Vector3f(rotation));
        particleConfig.get().addText(entry);
        particleConfig.save().join();
        spawnParticleText(world, id, text, fontId, size, position, rotation, true);
        return id;
    }

    @Nullable
    public ParticleTextEntry getParticleEntryById(@Nonnull String id) {
        for (ParticleTextEntry entry : particleConfig.get().getTexts()) {
            if (entry.getId().equalsIgnoreCase(id)) {
                return entry;
            }
        }
        return null;
    }

    public boolean removeParticleTextById(@Nonnull String id) {
        ParticleTextEntry entry = getParticleEntryById(id);
        if (entry == null) {
            return false;
        }

        particleConfig.get().getTexts().remove(entry);
        particleConfig.save().join();

        Ref<EntityStore> ref = activeParticleTexts.remove(entry.getId());
        if (ref != null && ref.isValid()) {
            World world = ref.getStore().getExternalData().getWorld();
            world.execute(() -> {
                if (ref.isValid()) {
                    ref.getStore().removeEntity(ref, RemoveReason.REMOVE);
                }
            });
        }

        return true;
    }

    private void spawnParticleText(@Nonnull World world, @Nonnull String id, @Nonnull String text, @Nonnull String fontId,
                                   float size, @Nonnull Vector3d position, @Nonnull Vector3f rotation, boolean log) {
        world.execute(() -> {
            Store<EntityStore> store = world.getEntityStore().getStore();
            Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();

            holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(new Vector3d(position), new Vector3f(rotation)));
            holder.addComponent(NetworkId.getComponentType(), new NetworkId(store.getExternalData().takeNextNetworkId()));
            holder.ensureComponent(UUIDComponent.getComponentType());
            holder.addComponent(Intangible.getComponentType(), Intangible.INSTANCE);
            holder.addComponent(ParticleTextComponent.getComponentType(), new ParticleTextComponent(id, text, fontId, size));

            Ref<EntityStore> ref = store.addEntity(holder, AddReason.SPAWN);
            if (ref != null && ref.isValid()) {
                activeParticleTexts.put(id, ref);
                if (log) {
                    LOGGER.at(Level.INFO).log("[FloatingText] Spawned particle text '%s' in world '%s'", id, world.getName());
                }
            }
        });
    }

    @Nonnull
    public FloatingTextConfig getModelConfig() {
        return modelConfig.get();
    }

    @Nonnull
    public ParticleTextConfig getParticleConfig() {
        return particleConfig.get();
    }

    private void migrateLegacyModelConfigIfNeeded() {
        Path dataDir = getDataDirectory();
        Path legacy = dataDir.resolve("config.json");
        Path model = dataDir.resolve("model_spawns.json");
        if (Files.exists(model) || !Files.exists(legacy)) {
            return;
        }
        try {
            Files.copy(legacy, model, StandardCopyOption.COPY_ATTRIBUTES);
            LOGGER.at(Level.INFO).log("[FloatingText] Migrated legacy config.json to model_spawns.json");
        } catch (IOException e) {
            LOGGER.at(Level.WARNING).withCause(e).log("[FloatingText] Failed to migrate legacy config.json");
        }
    }
}
