package de.marwinius.lumenui;

import de.marwinius.lumenui.holo.Theme;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;

/** Values from config.yml, read once per (re)load. */
public final class Settings {

    public final double distance;
    public final double scale;
    public final double drop;
    public final double maxDistance;
    public final Theme defaultTheme;
    public final int backdropAlpha;

    public final Sound clickSound;
    public final Sound hoverSound;

    public final String currency;
    public final double startingCoins;

    public final Statistic leaderboardStat;
    public final String leaderboardLabel;
    public final int leaderboardRefreshMinutes;

    public enum MenuType { DIALOG, FLOATING }

    public enum BedrockMode { DIALOG, CHEST, FLOATING }

    public final MenuType menuType;
    public final BedrockMode bedrockMode;

    public final double bgUnitX;
    public final double bgUnitY;
    public final double itemUnit;
    public final double textUnit;
    public final double layerGap;

    public Settings(FileConfiguration c) {
        distance = c.getDouble("panel.distance", 3.0);
        scale = c.getDouble("panel.scale", 0.004);
        drop = c.getDouble("panel.drop", 0.0);
        maxDistance = c.getDouble("panel.max-distance", 4.0);
        defaultTheme = Theme.parse(c.getString("panel.default-style"), Theme.DARK);
        backdropAlpha = Math.max(0, Math.min(255, c.getInt("panel.backdrop-dim", 140)));

        clickSound = sound(c.getString("sounds.click"), Sound.UI_BUTTON_CLICK);
        hoverSound = sound(c.getString("sounds.hover"), Sound.BLOCK_NOTE_BLOCK_HAT);

        currency = c.getString("economy.currency-symbol", "◆");
        startingCoins = c.getDouble("economy.starting-coins", 1000);

        Statistic stat;
        try {
            stat = Statistic.valueOf(c.getString("leaderboard.statistic", "PLAYER_KILLS").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            stat = Statistic.PLAYER_KILLS;
        }
        leaderboardStat = stat;
        leaderboardLabel = c.getString("leaderboard.label", "kills");
        leaderboardRefreshMinutes = Math.max(1, c.getInt("leaderboard.refresh-minutes", 5));

        menuType = "FLOATING".equalsIgnoreCase(c.getString("menu-type", "DIALOG")) ? MenuType.FLOATING : MenuType.DIALOG;
        BedrockMode bm;
        try {
            bm = BedrockMode.valueOf(c.getString("bedrock.mode", "DIALOG").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            bm = BedrockMode.DIALOG;
        }
        bedrockMode = bm;

        bgUnitX = c.getDouble("advanced.bg-unit-x", 0.125);
        bgUnitY = c.getDouble("advanced.bg-unit-y", 0.25);
        itemUnit = c.getDouble("advanced.item-unit", 1.0);
        textUnit = c.getDouble("advanced.text-unit", 0.25);
        layerGap = c.getDouble("advanced.layer-gap", 0.006);
    }

    @SuppressWarnings("deprecation")
    private static Sound sound(String name, Sound fallback) {
        if (name == null) return fallback;
        try {
            return Sound.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return fallback;
        }
    }
}
