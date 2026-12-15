package de.marwinius.lumenui.holo;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Collects the {@link Spec}s of one screen. Screens describe layout, the session spawns it. */
public final class Canvas {

    public enum Align { LEFT, CENTER, RIGHT }

    private final List<Spec> specs = new ArrayList<>();
    private final double textUnit;
    private boolean modal;

    public Canvas(double textUnit) {
        this.textUnit = textUnit;
    }

    public List<Spec> specs() {
        return specs;
    }

    /** Everything added after this belongs to a pop-up: while one exists, only pop-up buttons react. */
    public void beginModal() {
        modal = true;
    }

    public boolean hasModal() {
        for (Spec s : specs) if (s.modal) return true;
        return false;
    }

    public void rect(double x, double y, double w, double h, Color color, int layer) {
        specs.add(new Spec(Spec.Kind.RECT, layer, modal, x, y, w, h, color, null, null, null, false, null));
    }

    public void button(double x, double y, double w, double h, Color color, Color hover, int layer, Runnable action) {
        specs.add(new Spec(Spec.Kind.RECT, layer, modal, x, y, w, h, color, hover, action, null, false, null));
    }

    /** Width in layout px that a line of text will take at the given line height. */
    public double textWidth(Component text, double size) {
        String plain = PlainTextComponentSerializer.plainText().serialize(text);
        boolean bold = text.hasDecoration(TextDecoration.BOLD);
        return TextWidth.of(plain, bold) * size / (textUnit * 40.0);
    }

    public double textWidth(String text, double size, boolean bold) {
        return TextWidth.of(text, bold) * size / (textUnit * 40.0);
    }

    public void text(String s, double x, double baseline, double size, int rgb, Align align, boolean bold, boolean shadow, int layer) {
        Component c = Component.text(s, TextColor.color(rgb)).decoration(TextDecoration.BOLD, bold);
        text(c, x, baseline, size, align, shadow, layer);
    }

    public void text(Component c, double x, double baseline, double size, Align align, boolean shadow, int layer) {
        double width = textWidth(c, size);
        double cx = switch (align) {
            case LEFT -> x + width / 2.0;
            case CENTER -> x;
            case RIGHT -> x - width / 2.0;
        };
        specs.add(new Spec(Spec.Kind.TEXT, layer, modal, cx, baseline, width, size, null, null, null, c, shadow, null));
    }

    public void item(ItemStack item, double cx, double cy, double size, int layer) {
        specs.add(new Spec(Spec.Kind.ITEM, layer, modal, cx, cy, size, size, null, null, null, null, false, item));
    }
}
