package za.co.neroland.nerocoasters.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Every NeroCoasters item and block item has one grey tooltip line: its description key plus {@code .tooltip}. */
public final class Tooltips {

    private Tooltips() {
    }

    public static void add(String descriptionId, Consumer<Component> lines) {
        lines.accept(Component.translatable(descriptionId + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
