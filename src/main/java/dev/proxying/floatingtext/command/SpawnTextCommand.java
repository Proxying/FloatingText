package dev.proxying.floatingtext.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.proxying.floatingtext.FloatingTextPlugin;
import dev.proxying.floatingtext.util.TextCommandParser;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

public class SpawnTextCommand extends AbstractPlayerCommand {

    private final FloatingTextPlugin plugin;
    private final RequiredArg<String> textArg;

    public SpawnTextCommand(@NonNullDecl FloatingTextPlugin plugin) {
        super("spawnmodeltext", "Spawn model-based floating text at your head position");
        this.addAliases("spawntext");
        this.plugin = plugin;
        this.textArg = this.withRequiredArg("text", "Text to render (use quotes for spaces)", ArgTypes.STRING);
        this.setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(@NonNullDecl CommandContext context, @NonNullDecl Store<EntityStore> store, @NonNullDecl Ref<EntityStore> ref,
                           @NonNullDecl PlayerRef playerRef, @NonNullDecl World world) {
        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
        ModelComponent modelComponent = store.getComponent(ref, ModelComponent.getComponentType());
        if (transform == null || modelComponent == null) {
            context.sendMessage(Message.raw("You must be in a world to use this command."));
            return;
        }

        TextCommandParser.ParsedTextArgs parsed = TextCommandParser.parse(
                context.getInputString(),
                plugin.getModelConfig().getFonts(),
                plugin.getModelConfig().getDefaultFont(),
                plugin.getModelConfig().getDefaultSize()
        );
        if (parsed == null || parsed.text().isBlank()) {
            context.sendMessage(Message.raw("Usage: /spawnmodeltext <text> [font] [size]"));
            return;
        }

        String text = parsed.text();
        String font = parsed.fontId();
        float size = parsed.size();

        Vector3d pos = new Vector3d(transform.getPosition());
        pos.add(0.0, modelComponent.getModel().getEyeHeight(ref, store), 0.0);

        Vector3f rotation;
        HeadRotation headRotation = store.getComponent(ref, HeadRotation.getComponentType());
        if (headRotation != null) {
            rotation = new Vector3f(headRotation.getRotation());
        } else {
            rotation = new Vector3f(transform.getRotation());
        }

        String id = plugin.spawnModelAndPersist(world, text, font, size, pos, rotation);
        context.sendMessage(Message.raw("Spawned floating text. Id: " + id));
    }
}
