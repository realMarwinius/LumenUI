package de.marwinius.lumenui.data;

import de.marwinius.lumenui.holo.Theme;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Locale;

/** Per-player data, stored on the player itself (PersistentDataContainer), so no database is needed. */
public final class PlayerData {

    private final Plugin plugin;
    private final NamespacedKey themeKey;
    private final NamespacedKey coinsKey;

    public PlayerData(Plugin plugin) {
        this.plugin = plugin;
        this.themeKey = new NamespacedKey(plugin, "theme");
        this.coinsKey = new NamespacedKey(plugin, "coins");
    }

    public Theme theme(Player p, Theme fallback) {
        String v = p.getPersistentDataContainer().get(themeKey, PersistentDataType.STRING);
        return Theme.parse(v, fallback);
    }

    public void setTheme(Player p, Theme theme) {
        p.getPersistentDataContainer().set(themeKey, PersistentDataType.STRING, theme.name());
    }

    public double coins(Player p, double starting) {
        Double v = p.getPersistentDataContainer().get(coinsKey, PersistentDataType.DOUBLE);
        return v == null ? starting : v;
    }

    public void setCoins(Player p, double value) {
        p.getPersistentDataContainer().set(coinsKey, PersistentDataType.DOUBLE, value);
    }

    public Long questBase(Player p, String questId) {
        return p.getPersistentDataContainer().get(key("quest_base_" + questId), PersistentDataType.LONG);
    }

    public void setQuestBase(Player p, String questId, long value) {
        p.getPersistentDataContainer().set(key("quest_base_" + questId), PersistentDataType.LONG, value);
    }

    public boolean claimed(Player p, String questId) {
        PersistentDataContainer c = p.getPersistentDataContainer();
        return c.has(key("quest_claimed_" + questId), PersistentDataType.BYTE);
    }

    public void setClaimed(Player p, String questId) {
        p.getPersistentDataContainer().set(key("quest_claimed_" + questId), PersistentDataType.BYTE, (byte) 1);
    }

    private NamespacedKey key(String raw) {
        return new NamespacedKey(plugin, raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_"));
    }
}
