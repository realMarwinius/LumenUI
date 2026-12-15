package de.marwinius.lumenui.holo;

import org.bukkit.Color;

import java.util.Locale;

/** Panel styles a player can pick in Settings. Colours are ARGB. */
public enum Theme {

    DARK("Dark",
            argb(200, 12, 12, 18), argb(40, 255, 255, 255), argb(70, 242, 184, 75), argb(255, 242, 184, 75),
            0xF4F1EA, 0xB9B4A8, 0x1A1408, true),
    GLASS("Glass",
            argb(90, 20, 30, 45), argb(55, 255, 255, 255), argb(95, 127, 209, 255), argb(255, 127, 209, 255),
            0xFFFFFF, 0xD8E6F2, 0x0B1A26, true),
    VANILLA("Vanilla",
            argb(235, 198, 198, 198), argb(255, 139, 139, 139), argb(255, 160, 160, 255), argb(255, 85, 85, 85),
            0x3F3F3F, 0x555555, 0xFFFFFF, false);

    public final String displayName;
    public final Color panel;
    public final Color tile;
    public final Color tileHover;
    public final Color accent;
    public final int text;
    public final int subText;
    public final int onAccent;
    public final boolean shadow;

    Theme(String displayName, Color panel, Color tile, Color tileHover, Color accent,
          int text, int subText, int onAccent, boolean shadow) {
        this.displayName = displayName;
        this.panel = panel;
        this.tile = tile;
        this.tileHover = tileHover;
        this.accent = accent;
        this.text = text;
        this.subText = subText;
        this.onAccent = onAccent;
        this.shadow = shadow;
    }

    public static Color argb(int a, int r, int g, int b) {
        return Color.fromARGB(a, r, g, b);
    }

    public static Theme parse(String name, Theme fallback) {
        if (name == null) return fallback;
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
