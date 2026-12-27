package za.co.neroland.nerocoasters.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import za.co.neroland.nerocoasters.client.mesh.Paint;

/** The look of NeroCoasters' screens: flat graphite plates with lime accents, drawn from rectangles and text alone. */
final class Flat {

    static final int LIME = 0xFFC8F02E;
    static final int TEXT = 0xFFF1F4EA;
    static final int SUBTLE = 0xFFA3AB9B;
    static final int GOOD = 0xFF7DDC5C;
    static final int WARN = 0xFFFFBC42;
    static final int DANGER = 0xFFFF6B5E;
    static final int DIM = 0xFF5D645A;
    static final int EDGE = 0xFF3A4138;
    static final int WELL = 0xFF0C0F0C;
    static final int DARK = 0xFF12150F;

    private static final int PANEL = 0xF5181C18;
    private static final int PLATE = 0xFF262C25;
    private static final int PLATE_HOT = 0xFF343C32;
    private static final int PLATE_OFF = 0xFF1C201B;
    private static final int LIME_HOT = 0xFFDDFF5A;
    private static final int RED = 0xFF7A241D;
    private static final int RED_HOT = 0xFF9A3027;
    private static final int SWITCH_W = 20;
    private static final int SWITCH_H = 10;

    private Flat() {
    }

    enum Align {
        LEFT, MIDDLE, RIGHT
    }

    static void frame(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int fill, int edge) {
        graphics.fill(x, y, x + w, y + h, edge);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    /** A screen's background with its lime top edge. */
    static void panel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        frame(graphics, x, y, w, h, PANEL, EDGE);
        graphics.fill(x, y, x + w, y + 2, LIME);
    }

    /** A sunken field that shows something. */
    static void well(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        frame(graphics, x, y, w, h, WELL, EDGE);
    }

    /** A bar filled from the left, {@code share} thousandths full. */
    static void bar(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int share, int color) {
        well(graphics, x, y, w, h);
        int filled = (int) ((w - 2L) * Math.max(0, Math.min(1000, share)) / 1000);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + h - 1, color);
    }

    /** One line of text no wider than {@code room}, at most {@code size} times full size, in a box from {@code x}. */
    static void text(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int room, int color, float size,
            Align align) {
        TextFit.Fit fit = TextFit.fit(text, room, size, font::width);
        float w = font.width(fit.text()) * fit.scale();
        float left = switch (align) {
            case LEFT -> x;
            case MIDDLE -> x + (room - w) / 2;
            case RIGHT -> x + room - w;
        };
        float top = y + 4 * (size - fit.scale());
        //? if >=1.21.6 {
        graphics.pose().pushMatrix();
        graphics.pose().translate(left, top);
        graphics.pose().scale(fit.scale(), fit.scale());
        graphics.text(font, fit.text(), 0, 0, color, false);
        graphics.pose().popMatrix();
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0);
        graphics.pose().scale(fit.scale(), fit.scale(), 1);
        graphics.text(font, fit.text(), 0, 0, color, false);
        graphics.pose().popPose();
        *///?}
    }

    static void text(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int room, int color, Align align) {
        text(graphics, font, text, x, y, room, color, 1, align);
    }

    /** A small caption. */
    static void caption(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int room, Align align) {
        text(graphics, font, text.getString(), x, y, room, SUBTLE, TextFit.SMALLEST, align);
    }

    /** A straight line of squares, for the little drawings. */
    static void line(GuiGraphicsExtractor graphics, double x, double y, double toX, double toY, int thick, int color) {
        int steps = (int) Math.ceil(Math.max(Math.abs(toX - x), Math.abs(toY - y)));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            int px = (int) Math.round(x + (toX - x) * t - thick / 2.0);
            int py = (int) Math.round(y + (toY - y) * t - thick / 2.0);
            graphics.fill(px, py, px + thick, py + thick, color);
        }
    }

    /** What a {@link Push} looks like. */
    enum Kind {
        PLAIN,
        /** The main thing to do here: lime. */
        MAIN,
        /** Stops things: red. */
        STOP,
        /** A label with an on/off switch. */
        SWITCH
    }

    /** Something on a screen that is not always there. */
    interface Piece {

        void there(boolean there);
    }

    /** Vanilla's button (click, sound, keyboard, narration, hover text) with its own drawing. */
    static final class Push extends Button implements Piece {

        private final Kind kind;
        /** Chosen, or switched on. */
        private boolean on;
        private Glyph glyph;
        /** The label stands beside the drawing. */
        private boolean named;
        /** The paint it stands for: 0 for the kind's own colours, -1 when it is no paint. */
        private int paint = -1;
        private String said;

        Push(int x, int y, int w, int h, Kind kind, Component label, Component hover, Runnable press) {
            super(x, y, w, h, label, button -> press.run(), DEFAULT_NARRATION);
            this.kind = kind;
            say(hover);
        }

        /** What it says under the mouse. */
        void say(Component hover) {
            if (!hover.getString().equals(said)) {
                said = hover.getString();
                setTooltip(Tooltip.create(hover));
            }
        }

        /** Shows it as it is now. */
        void show(boolean works, boolean chosen) {
            active = works;
            on = chosen;
        }

        @Override
        public void there(boolean there) {
            visible = there;
        }

        /** Shows a drawing in place of its label. */
        Push with(Glyph drawing) {
            glyph = drawing;
            return this;
        }

        /** Shows a drawing with its label beside it. */
        Push beside(Glyph drawing) {
            named = true;
            return with(drawing);
        }

        /** Shows a paint in place of its label. */
        Push painted(int number) {
            paint = number;
            return this;
        }

        private void swatch(GuiGraphicsExtractor graphics, boolean hot) {
            frame(graphics, getX(), getY(), getWidth(), getHeight(), Paint.of(paint, WELL),
                    on ? LIME : hot ? TEXT : EDGE);
            if (paint == 0) {
                line(graphics, getX() + 2, getY() + getHeight() - 2, getX() + getWidth() - 2, getY() + 2, 1, SUBTLE);
            }
            if (on) {
                graphics.fill(getX(), getY() + getHeight(), getX() + getWidth(), getY() + getHeight() + 1, LIME);
            } else if (!active) {
                graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, 0x90171B16);
            }
        }

        private void draw(GuiGraphicsExtractor graphics) {
            Font font = Minecraft.getInstance().font;
            boolean hot = active && (isHovered() || isFocused());
            if (paint >= 0) {
                swatch(graphics, hot);
                return;
            }
            boolean lime = kind == Kind.MAIN && active || kind == Kind.PLAIN && on;
            int fill = lime ? hot ? LIME_HOT : LIME : !active ? PLATE_OFF
                    : kind == Kind.STOP && !on ? hot ? RED_HOT : RED : hot ? PLATE_HOT : PLATE;
            int color = lime ? DARK : active ? TEXT : DIM;
            frame(graphics, getX(), getY(), getWidth(), getHeight(), fill, hot ? LIME : lime ? fill : EDGE);
            if (named) {
                glyph.draw(graphics, getX() + 2, getY() + (getHeight() - Glyph.SIZE) / 2, color);
                text(graphics, font, getMessage().getString(), getX() + Glyph.SIZE + 5, getY() + (getHeight() - 8) / 2,
                        getWidth() - Glyph.SIZE - 8, color, Align.LEFT);
                return;
            }
            if (glyph != null) {
                glyph.draw(graphics, getX() + (getWidth() - Glyph.SIZE) / 2, getY() + (getHeight() - Glyph.SIZE) / 2, color);
                return;
            }
            int y = getY() + (getHeight() - 8) / 2;
            String label = getMessage().getString();
            if (kind != Kind.SWITCH) {
                int edge = getWidth() < 30 ? 1 : 3;
                int room = getWidth() - 2 * edge;
                if (getHeight() >= 18 && font.width(label) * TextFit.SMALLEST > room && label.indexOf(' ') > 0) {
                    int top = getY() + getHeight() / 2 - 8;
                    for (String line : TextFit.lines(label, (int) (room / TextFit.SMALLEST), 2, font::width)) {
                        text(graphics, font, line, getX() + edge, top, room, color, TextFit.SMALLEST, Align.MIDDLE);
                        top += 7;
                    }
                    return;
                }
                text(graphics, font, label, getX() + edge, y, getWidth() - 2 * edge, color, Align.MIDDLE);
                return;
            }
            int track = getX() + getWidth() - SWITCH_W - 4;
            int top = getY() + (getHeight() - SWITCH_H) / 2;
            text(graphics, font, label, getX() + 5, y, track - getX() - 8, color, Align.LEFT);
            frame(graphics, track, top, SWITCH_W, SWITCH_H, on ? active ? LIME : DIM : WELL, on ? LIME : DIM);
            int knob = on ? track + SWITCH_W - SWITCH_H + 1 : track + 2;
            graphics.fill(knob, top + 2, knob + SWITCH_H - 4, top + SWITCH_H - 2, on ? DARK : active ? TEXT : DIM);
        }

        //? if >=26.4 {
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            draw(graphics);
        }
        //?} else if >=26.1 {
        /*@Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            draw(graphics);
        }
        *///?} else if >=1.21.11 {
        /*@Override
        protected void renderContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            draw(graphics);
        }
        *///?} else {
        /*@Override
        public void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            draw(graphics);
        }
        *///?}
    }

    /** An area that only has a hover text; the screen draws what is there itself. */
    static final class Reading extends Button implements Piece {

        private String said = "";

        Reading(int x, int y, int w, int h) {
            super(x, y, w, h, Component.empty(), button -> { }, DEFAULT_NARRATION);
            active = false;
        }

        @Override
        public void there(boolean there) {
            visible = there;
        }

        void say(Component hover) {
            if (!said.equals(hover.getString())) {
                said = hover.getString();
                setTooltip(Tooltip.create(hover));
            }
        }

        //? if >=26.4 {
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
        }
        //?} else if >=26.1 {
        /*@Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        }
        *///?} else if >=1.21.11 {
        /*@Override
        protected void renderContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        }
        *///?} else {
        /*@Override
        public void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        }
        *///?}
    }
}
