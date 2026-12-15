package de.marwinius.lumenui.holo;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;

/** One thing to draw: a filled rectangle, a line of text or an item icon. */
public final class Spec {

    public enum Kind { RECT, TEXT, ITEM }

    public final Kind kind;
    public final int layer;
    public final boolean modal;

    // RECT: box in layout px. TEXT: x = centre, y = baseline, h = line height. ITEM: x/y = centre, w = size.
    public final double x;
    public final double y;
    public final double w;
    public final double h;

    public final Color color;
    public final Color hoverColor;
    public final Runnable action;

    public final Component text;
    public final boolean shadow;
    public final ItemStack item;

    Spec(Kind kind, int layer, boolean modal, double x, double y, double w, double h,
         Color color, Color hoverColor, Runnable action, Component text, boolean shadow, ItemStack item) {
        this.kind = kind;
        this.layer = layer;
        this.modal = modal;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.color = color;
        this.hoverColor = hoverColor;
        this.action = action;
        this.text = text;
        this.shadow = shadow;
        this.item = item;
    }

    public boolean clickable() {
        return kind == Kind.RECT && action != null;
    }

    public boolean contains(double px, double py) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }
}
