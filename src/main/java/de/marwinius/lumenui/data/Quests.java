package de.marwinius.lumenui.data;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/** Quests from quests.yml. Progress = statistic now minus the value when the player first saw the quest. */
public final class Quests {

    public record Quest(String id, String name, Statistic stat, Material material, EntityType entity, long goal,
                        double divisor, String unit, double rewardCoins, String rewardText, List<String> commands) {

        long raw(Player p) {
            try {
                return switch (stat.getType()) {
                    case UNTYPED -> p.getStatistic(stat);
                    case BLOCK, ITEM -> material == null ? 0 : p.getStatistic(stat, material);
                    case ENTITY -> entity == null ? 0 : p.getStatistic(stat, entity);
                };
            } catch (IllegalArgumentException e) {
                return 0;
            }
        }

        public String format(long value) {
            if (divisor <= 1) return Long.toString(value);
            double v = value / divisor;
            return String.format(Locale.US, v >= 10 ? "%.0f" : "%.1f", v);
        }

        public String countText(long progress) {
            String u = unit == null || unit.isEmpty() ? "" : " " + unit;
            return format(Math.min(progress, goal)) + " / " + format(goal) + u;
        }
    }

    private final List<Quest> quests = new ArrayList<>();
    private final PlayerData data;

    public Quests(File file, PlayerData data, Logger log) {
        this.data = data;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yml.getConfigurationSection("quests");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            Statistic stat;
            try {
                stat = Statistic.valueOf(s.getString("statistic", "").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                log.warning("quests.yml: unknown statistic for " + id);
                continue;
            }
            String target = s.getString("target");
            Material mat = null;
            EntityType ent = null;
            if (target != null) {
                if (stat.getType() == Statistic.Type.ENTITY) {
                    try {
                        ent = EntityType.valueOf(target.toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        log.warning("quests.yml: unknown entity for " + id);
                        continue;
                    }
                } else {
                    mat = Material.matchMaterial(target);
                }
            }
            if (stat.getType() != Statistic.Type.UNTYPED && mat == null && ent == null) {
                log.warning("quests.yml: " + id + " needs a target for " + stat);
                continue;
            }
            quests.add(new Quest(id, s.getString("name", id), stat, mat, ent, Math.max(1, s.getLong("goal", 1)),
                    s.getDouble("display-divisor", 1), s.getString("unit", ""),
                    s.getDouble("reward.coins", 0), s.getString("reward.text", ""),
                    s.getStringList("reward.commands")));
        }
    }

    public List<Quest> all() {
        return quests;
    }

    public long progress(Player p, Quest q) {
        long now = q.raw(p);
        Long base = data.questBase(p, q.id());
        if (base == null) {
            data.setQuestBase(p, q.id(), now);
            return 0;
        }
        return Math.max(0, now - base);
    }

    public boolean done(Player p, Quest q) {
        return progress(p, q) >= q.goal();
    }

    public boolean claimed(Player p, Quest q) {
        return data.claimed(p, q.id());
    }

    public int readyCount(Player p) {
        int n = 0;
        for (Quest q : quests) if (!claimed(p, q) && done(p, q)) n++;
        return n;
    }

    /** Pays out a finished quest once. Returns false if it was not finished or already claimed. */
    public boolean claim(Player p, Quest q, Wallet wallet) {
        if (claimed(p, q) || !done(p, q)) return false;
        data.setClaimed(p, q.id());
        if (q.rewardCoins() > 0) wallet.deposit(p, q.rewardCoins());
        for (String cmd : q.commands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", p.getName()));
        }
        return true;
    }
}
