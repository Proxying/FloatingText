package dev.proxying.floatingtext.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.proxying.floatingtext.FloatingTextPlugin;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

public class RemoveTextCommand extends AbstractPlayerCommand {

    private final FloatingTextPlugin plugin;
    private final RequiredArg<String> idArg;

    public RemoveTextCommand(@NonNullDecl FloatingTextPlugin plugin) {
        super("removemodeltext", "Remove model-based floating text by id");
        this.addAliases("removetext");
        this.plugin = plugin;
        this.idArg = this.withRequiredArg("id", "Floating text id", ArgTypes.STRING);
    }

    @Override
    protected void execute(@NonNullDecl CommandContext context, @NonNullDecl Store<EntityStore> store,
                           @NonNullDecl Ref<EntityStore> ref, @NonNullDecl PlayerRef playerRef,
                           @NonNullDecl World world) {
        String id = idArg.get(context);
        boolean removed = plugin.removeModelTextById(id);
        if (removed) {
            context.sendMessage(Message.raw("Removed floating text '" + id + "'."));
        } else {
            context.sendMessage(Message.raw("No floating text found with id '" + id + "'."));
        }
    }
}
