package de.marwinius.lumenui.dialog;

import de.marwinius.lumenui.holo.Theme;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

import java.util.List;

/**
 * How a dialog looks. {@link #plain()} is vanilla text only (works for everyone);
 * {@link #pack(Theme)} uses the LumenUI resource pack's font: icons, a banner and
 * coloured bars. Only players who loaded the pack get the pack skin, because without
 * the pack those characters would show up as broken boxes.
 */
public abstract class Skin {

    /** Icons in the pack font. Must match the order in tools/pack_art.py. */
    public enum Glyph {
        HOME(''), SHOP(''), QUESTS(''), LEADERBOARD(''), SETTINGS(''),
        CLOSE(''), BACK(''), COIN(''), CHECK('');

        final char ch;

        Glyph(char ch) {
            this.ch = ch;
        }
    }

    static final TextColor WHITE = TextColor.color(0xFFFFFF);
    static final TextColor GRAY = TextColor.color(0xAAAAAA);
    static final TextColor GREEN = TextColor.color(0x7EE08A);

    /** Dialog title, e.g. "Quests". */
    abstract Component title(Glyph icon, String text);

    /** A button label with its icon in front. */
    abstract Component label(Glyph icon, Component label);

    /** Lines shown at the top of every dialog body. */
    abstract List<DialogBody> header();

    /** A progress bar for quests. */
    abstract Component bar(long progress, long goal, boolean done);

    /** The colour for highlights (balance, ranks, titles). */
    abstract TextColor accent();

    /** A money amount with the currency symbol (or the coin icon in the pack skin). */
    abstract Component money(String amount, String symbol);

    static Skin plain() {
        return PLAIN;
    }

    static Skin pack(Theme theme) {
        return new Pack(theme);
    }

    private static final Skin PLAIN = new Skin() {
        @Override
        Component title(Glyph icon, String text) {
            return Component.text(text, WHITE);
        }

        @Override
        Component label(Glyph icon, Component label) {
            return label;
        }

        @Override
        List<DialogBody> header() {
            return List.of();
        }

        @Override
        Component bar(long progress, long goal, boolean done) {
            int filled = filled(progress, goal);
            return Component.text("■".repeat(filled) + "□".repeat(SEGMENTS - filled), done ? GREEN : accent());
        }

        @Override
        TextColor accent() {
            return TextColor.color(0xF2B84B);
        }

        @Override
        Component money(String amount, String symbol) {
            return Component.text(amount + " " + symbol, accent());
        }
    };

    private static final class Pack extends Skin {
        private static final Key FONT = Key.key("lumenui", "ui");
        private static final char BANNER = '';
        private static final char BAR_FULL = '';
        private static final char BAR_EMPTY = '';
        private static final char DIVIDER = '';

        private final Theme theme;

        Pack(Theme theme) {
            this.theme = theme;
        }

        private static Component glyph(char c, TextColor color) {
            return Component.text(String.valueOf(c), color).font(FONT);
        }

        @Override
        Component title(Glyph icon, String text) {
            return glyph(icon.ch, WHITE).append(Component.text(" " + text, accent()));
        }

        @Override
        Component label(Glyph icon, Component label) {
            return glyph(icon.ch, WHITE).append(Component.text(" ")).append(label);
        }

        @Override
        List<DialogBody> header() {
            return List.of(
                    DialogBody.plainMessage(glyph(BANNER, WHITE)),
                    DialogBody.plainMessage(glyph(DIVIDER, TextColor.color(theme.accent.asRGB())), 220));
        }

        @Override
        Component bar(long progress, long goal, boolean done) {
            int filled = filled(progress, goal);
            TextColor on = done ? GREEN : accent();
            return Component.text(String.valueOf(BAR_FULL).repeat(filled), on).font(FONT)
                    .append(Component.text(String.valueOf(BAR_EMPTY).repeat(SEGMENTS - filled), GRAY).font(FONT));
        }

        @Override
        TextColor accent() {
            // Vanilla's accent is dark grey; on the dark dialog background a light colour reads better.
            return theme == Theme.VANILLA ? TextColor.color(0xE0E0E0) : TextColor.color(theme.accent.asRGB());
        }

        @Override
        Component money(String amount, String symbol) {
            return Component.text(amount + " ", accent()).append(glyph(Glyph.COIN.ch, WHITE));
        }
    }

    static final int SEGMENTS = 12;

    static int filled(long progress, long goal) {
        return (int) Math.round(Math.min(1.0, progress / (double) goal) * SEGMENTS);
    }
}
