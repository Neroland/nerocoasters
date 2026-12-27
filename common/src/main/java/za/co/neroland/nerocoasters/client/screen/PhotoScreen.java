package za.co.neroland.nerocoasters.client.screen;

import java.io.IOException;
import java.io.InputStream;

import com.mojang.blaze3d.platform.NativeImage;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.1 {
import net.minecraft.client.gui.components.PlayerFaceExtractor;
//?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import za.co.neroland.nerocoasters.client.RideNumbers;
import za.co.neroland.nerocoasters.client.RideRenderer;
import za.co.neroland.nerocoasters.client.mesh.PhotoPicture;
import za.co.neroland.nerocoasters.client.mesh.PhotoPicture.Face;
import za.co.neroland.nerocoasters.client.mesh.Skin;
import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.ride.Photo;

/** An on-ride photo in its frame, with how fast, how hard and how high it was under it. */
public final class PhotoScreen extends FlatScreen {

    private static final int PICTURE_WIDE = 240;
    private static final int PICTURE_HIGH = 150;
    /** Pixels of the picture to one of the screen, which is itself drawn larger. */
    private static final int SHARP = 2;
    private static final int WIDE = PICTURE_WIDE + 2 * PAD;
    private static final int HIGH = PICTURE_HIGH + 80;
    /** Pixels of a face, along each side. */
    private static final int FACE = 8;

    private final Photo photo;
    private final String ride;
    private final String rider;
    private final PhotoPicture.Picture drawn;
    private @Nullable PlanPicture picture;

    public PhotoScreen(Photo photo, @Nullable Screen parent) {
        super(Component.translatable("nerocoasters.photo.title"), parent, WIDE, HIGH);
        this.photo = photo;
        String name = TextFit.clean(photo.ride());
        ride = name.isEmpty() ? Names.family(photo.livery().family()).getString() : name;
        rider = photo.name().map(TextFit::clean).orElse("");
        drawn = PhotoPicture.draw(photo, PICTURE_WIDE * SHARP, PICTURE_HIGH * SHARP, skin());
    }

    /** Opens it over the game. */
    public static void open(Photo photo) {
        open(new PhotoScreen(photo, null));
    }

    @Override
    protected void init() {
        super.init();
        if (picture == null) {
            picture = new PlanPicture("ride_photo_picture", PICTURE_WIDE * SHARP, PICTURE_HIGH * SHARP);
            picture.show(drawn.pixels());
        }
        addRenderableWidget(new Flat.Push(left() + WIDE - PAD - 60, top() + HIGH - 22, 60, 16, Flat.Kind.MAIN,
                Component.translatable("nerocoasters.photo.done"), Component.translatable("nerocoasters.photo.done.hover"),
                this::onClose));
    }

    @Override
    public void removed() {
        super.removed();
        if (picture != null) {
            picture.close();
            picture = null;
        }
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics, int x, int y) {
        int px = x + PAD;
        int py = y + PAD;
        Flat.frame(graphics, px - 2, py - 2, PICTURE_WIDE + 4, PICTURE_HIGH + 4, Flat.DARK, Flat.LIME);
        if (picture != null) {
            picture.blit(graphics, px, py, PICTURE_WIDE, PICTURE_HIGH);
            face(graphics, px, py);
        }
        int under = py + PICTURE_HIGH + 8;
        int half = PICTURE_WIDE / 2;
        Flat.text(graphics, font, ride, px, under, half + 30, Flat.LIME, Flat.Align.LEFT);
        Flat.text(graphics, font, Component.translatable("nerocoasters.photo.day", photo.day() + 1).getString(), px + half + 30,
                under, half - 30, Flat.SUBTLE, Flat.Align.RIGHT);
        int third = PICTURE_WIDE / 3;
        number(graphics, "speed", photo.speed(), px, under + 14, third);
        number(graphics, "force", photo.force(), px + third, under + 14, third);
        number(graphics, "height", photo.height(), px + 2 * third, under + 14, third);
        if (!rider.isEmpty()) {
            Flat.text(graphics, font, Component.translatable("nerocoasters.photo.rider", rider).getString(), px, y + HIGH - 18,
                    PICTURE_WIDE - 68, Flat.TEXT, Flat.Align.LEFT);
        }
    }

    private void number(GuiGraphicsExtractor graphics, String what, float value, int x, int y, int room) {
        Flat.caption(graphics, font, Component.translatable("nerocoasters.hud." + what), x, y, room, Flat.Align.LEFT);
        Flat.text(graphics, font, Component.translatable("nerocoasters.hud." + what + ".value", RideNumbers.digits(value))
                .getString(), x, y + 9, room - 4, Flat.TEXT, Flat.Align.LEFT);
    }

    /** Puts the rider's own face over the drawn one, when they asked for their name on it and are online. */
    private void face(GuiGraphicsExtractor graphics, int x, int y) {
        Face at = drawn.face();
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = at == null || rider.isEmpty() || connection == null ? null : connection.getPlayerInfo(rider);
        if (info == null) {
            return;
        }
        float ax = (float) at.acrossX() * PICTURE_WIDE / FACE;
        float ay = (float) at.acrossY() * PICTURE_HIGH / FACE;
        float bx = (float) at.downX() * PICTURE_WIDE / FACE;
        float by = (float) at.downY() * PICTURE_HIGH / FACE;
        float cx = x + (float) at.x() * PICTURE_WIDE;
        float cy = y + (float) at.y() * PICTURE_HIGH;
        graphics.enableScissor(x, y, x + PICTURE_WIDE, y + PICTURE_HIGH);
        //? if >=1.21.6 {
        graphics.pose().pushMatrix();
        graphics.pose().mul(new org.joml.Matrix3x2f(ax, ay, bx, by, cx, cy));
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().last().pose().mul(new org.joml.Matrix4f(ax, ay, 0, 0, bx, by, 0, 0, 0, 0, 1, 0, cx, cy, 0, 1));
        *///?}
        //? if >=26.1 {
        PlayerFaceExtractor.extractRenderState(graphics, info.getSkin(), 0, 0, FACE);
        //?} else if >=1.20.2 {
        /*net.minecraft.client.gui.components.PlayerFaceRenderer.draw(graphics, info.getSkin(), 0, 0, FACE);
        *///?} else {
        /*net.minecraft.client.gui.components.PlayerFaceRenderer.draw(graphics, info.getSkinLocation(), 0, 0, FACE);
        *///?}
        //? if >=1.21.6 {
        graphics.pose().popMatrix();
        //?} else {
        /*graphics.pose().popPose();
        *///?}
        graphics.disableScissor();
    }

    /** The texture of the rides as pixels, or null when it cannot be read; packs may have it larger. */
    private static int @Nullable [] skin() {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(RideRenderer.TEXTURE);
                NativeImage image = NativeImage.read(in)) {
            int[] out = new int[Skin.SIZE * Skin.SIZE];
            for (int i = 0; i < out.length; i++) {
                int x = i % Skin.SIZE * image.getWidth() / Skin.SIZE;
                int y = i / Skin.SIZE * image.getHeight() / Skin.SIZE;
                //? if >=1.21.2 {
                out[i] = image.getPixel(x, y);
                //?} else {
                /*int abgr = image.getPixelRGBA(x, y);
                out[i] = abgr & 0xFF00FF00 | abgr >> 16 & 0xFF | (abgr & 0xFF) << 16;
                *///?}
            }
            return out;
        } catch (IOException e) {
            return null;
        }
    }
}
