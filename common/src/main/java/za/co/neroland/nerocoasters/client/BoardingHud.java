package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.ride.Guide;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Tells the player at a station how to get on, and in their seat when the train leaves and how to get off. While there is
 * a free seat, arrows show which cars have one.
 */
public final class BoardingHud {

    /** The server repeats itself more often than this many ticks for as long as it holds. */
    private static final int HOLDS = 60;
    /** Above the hearts, the hunger bar and the line for messages. */
    private static final int ABOVE_BOTTOM = 92;
    private static final int PADDING = 7;
    private static final int LINE = 11;
    private static final int WIDEST = 240;
    private static final double ARROWS = 10;
    private static final double OVER_CAR = 0.35;
    private static final int PANEL = 0xD0181C18;
    private static final int EDGE = 0xFF3A4138;
    private static final int LIME = 0xFFC8F02E;
    private static final int AMBER = 0xFFFFB02E;
    private static final int TEXT = 0xFFF1F4EA;
    private static final int SUBTLE = 0xFFA3AB9B;

    private static Guide guide = Guide.NONE;
    private static int left;
    /** Where the arrows point to. */
    private static List<Vec> arrows = List.of();

    private BoardingHud() {
    }

    static void told(Guide next) {
        guide = next;
        left = HOLDS;
    }

    static void clear() {
        guide = Guide.NONE;
        arrows = List.of();
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft) {
        if (left > 0) {
            left--;
        }
        if (left == 0) {
            guide = Guide.NONE;
        }
        arrows = List.of();
        if (guide.state() != Guide.State.GET_ON || minecraft.player == null || minecraft.level == null
                || !RideSettings.on(RideSettings.Option.BOARDING_HELP)) {
            return;
        }
        List<Vec> found = new ArrayList<>();
        for (CarEntity car : minecraft.level.getEntitiesOfClass(CarEntity.class,
                minecraft.player.getBoundingBox().inflate(ARROWS), car -> !car.locked() && car.free() > 0)) {
            AABB box = car.getBoundingBox();
            found.add(new Vec((box.minX + box.maxX) / 2, box.maxY + OVER_CAR, (box.minZ + box.maxZ) / 2));
        }
        arrows = found;
    }

    static List<Vec> arrows() {
        return arrows;
    }

    static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (guide.state() == Guide.State.NONE || minecraft.player == null || minecraft.gui.hud.isHidden()
                || !RideSettings.on(RideSettings.Option.BOARDING_HELP)) {
            return;
        }
        Font font = minecraft.font;
        List<FormattedCharSequence> first = font.split(first(minecraft), WIDEST);
        List<FormattedCharSequence> all = new ArrayList<>(first);
        Component second = second(minecraft);
        if (second != null) {
            all.addAll(font.split(second, WIDEST));
        }
        int width = 2 * PADDING + 2;
        for (FormattedCharSequence line : all) {
            width = Math.max(width, font.width(line) + 2 * PADDING);
        }
        int height = all.size() * LINE + PADDING;
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() - ABOVE_BOTTOM - height;
        boolean trouble = guide.state() == Guide.State.TROUBLE;
        graphics.fill(x, y, x + width, y + height, EDGE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL);
        graphics.fill(x, y + height - 2, x + width, y + height, trouble ? AMBER : LIME);
        for (int i = 0; i < all.size(); i++) {
            FormattedCharSequence line = all.get(i);
            int colour = i >= first.size() ? SUBTLE : guide.state() == Guide.State.GET_ON ? LIME : TEXT;
            graphics.text(font, line, x + (width - font.width(line)) / 2, y + PADDING - 2 + i * LINE, colour, false);
        }
    }

    private static Component first(Minecraft minecraft) {
        return switch (guide.state()) {
            case GET_ON -> guide.price() > 0
                    ? Component.translatable("nerocoasters.guide.get_on.price",
                            minecraft.options.keyUse.getTranslatedKeyMessage(), guide.price())
                    : Component.translatable("nerocoasters.guide.get_on",
                            minecraft.options.keyUse.getTranslatedKeyMessage());
            case FULL -> Component.translatable("nerocoasters.guide.full");
            case BACK -> guide.seconds() > 0 ? Component.translatable("nerocoasters.guide.back", guide.seconds())
                    : Component.translatable("nerocoasters.guide.back.soon");
            case LEAVES -> guide.seconds() > 0 ? Component.translatable("nerocoasters.guide.leaves", guide.seconds())
                    : Component.translatable("nerocoasters.guide.leaves.soon");
            case LEAVES_FULL -> Component.translatable("nerocoasters.guide.leaves_full");
            case LEAVES_SENT -> Component.translatable("nerocoasters.guide.leaves_sent");
            case TROUBLE -> Component.translatable("nerocoasters.guide.trouble",
                    Component.translatable(Guide.key(guide.status(), guide.flat())));
            case NONE -> Component.empty();
        };
    }

    /** What the player can do about it, or how they get off again. */
    private static @Nullable Component second(Minecraft minecraft) {
        if (guide.state() == Guide.State.TROUBLE && guide.runs()) {
            return Component.translatable(Guide.key(guide.status(), guide.flat()) + ".hint");
        }
        if (guide.state() == Guide.State.LEAVES_SENT && guide.runs()) {
            return Component.translatable("nerocoasters.guide.leaves_sent.hint");
        }
        return guide.seated() ? Component.translatable("nerocoasters.guide.get_off",
                minecraft.options.keyShift.getTranslatedKeyMessage()) : null;
    }
}
