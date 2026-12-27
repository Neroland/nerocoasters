package za.co.neroland.nerocoasters.command;

import java.util.Map;
import java.util.WeakHashMap;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.11 {
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
//?}

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.data.CoasterData;

/**
 * {@code /nerocoasters}. Every player: {@code privacy export}, their own data as JSON to copy. Operators in creative
 * mode: {@code gallery}, {@code gallery build} and {@code gallery clear} ({@link GalleryCommands}). Nothing here logs a player or a position.
 */
public final class CoasterCommands {

    /** Milliseconds between two exports by one player. */
    private static final long EXPORT_COOLDOWN = 10_000L;
    private static final Map<ServerPlayer, Long> LAST_EXPORT = new WeakHashMap<>();

    private CoasterCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NeroCoastersCommon.MOD_ID)
                .then(Commands.literal("privacy")
                        .then(Commands.literal("export").executes(CoasterCommands::export)))
                .then(operators(Commands.literal("gallery"))
                        .executes(GalleryCommands::build)
                        .then(Commands.literal("build").executes(GalleryCommands::start))
                        .then(Commands.literal("clear").executes(GalleryCommands::clear))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> operators(
            LiteralArgumentBuilder<CommandSourceStack> node) {
        //? if >=1.21.11 {
        return node.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
        //?} else {
        /*return node.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS));
        *///?}
    }

    /** Only the one who asked sees the answer; nothing is written to disk or logged. */
    private static int export(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        long now = System.currentTimeMillis();
        Long last = LAST_EXPORT.get(player);
        if (last != null && now >= last && now - last < EXPORT_COOLDOWN) {
            c.getSource().sendFailure(Component.translatable("nerocoasters.privacy.export.cooldown"));
            return 0;
        }
        LAST_EXPORT.put(player, now);
        JsonElement data = CoasterData.export(c.getSource().getServer(), player.getUUID());
        if (data == null) {
            c.getSource().sendSuccess(() -> Component.translatable("nerocoasters.privacy.export.none"), false);
            return 1;
        }
        String json = new GsonBuilder().disableHtmlEscaping().create().toJson(data);
        Component copy = Component.translatable("nerocoasters.privacy.export.copy").withStyle(style -> style
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.CopyToClipboard(json))
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("nerocoasters.privacy.export.hover"))));
        c.getSource().sendSuccess(() -> Component.translatable("nerocoasters.privacy.export.done", copy), false);
        c.getSource().sendSuccess(() -> Component.literal(json), false);
        return 1;
    }
}
