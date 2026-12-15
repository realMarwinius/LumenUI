package de.marwinius.lumenui.data;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Ranking of all players by one statistic. Rebuilt every few minutes on the main thread. */
public final class Leaderboard {

    public record Entry(UUID uuid, String name, long value) {
    }

    private static final int MAX_PLAYERS_SCANNED = 2000;

    private final Statistic stat;
    private List<Entry> entries = List.of();

    public Leaderboard(Statistic stat) {
        this.stat = stat;
    }

    public void refresh() {
        if (stat.getType() != Statistic.Type.UNTYPED) return;
        OfflinePlayer[] all = Bukkit.getOfflinePlayers();
        Arrays.sort(all, Comparator.comparingLong(OfflinePlayer::getLastPlayed).reversed());
        List<Entry> list = new ArrayList<>();
        for (int i = 0; i < all.length && i < MAX_PLAYERS_SCANNED; i++) {
            OfflinePlayer op = all[i];
            if (op.getName() == null) continue;
            try {
                Player online = op.getPlayer();
                long v = online != null ? online.getStatistic(stat) : op.getStatistic(stat);
                list.add(new Entry(op.getUniqueId(), op.getName(), v));
            } catch (Exception ignored) {
                // players without a stats file
            }
        }
        list.sort(Comparator.comparingLong(Entry::value).reversed());
        entries = List.copyOf(list);
    }

    public List<Entry> entries() {
        return entries;
    }

    /** 1-based rank, or -1 if the player is not listed. */
    public int rankOf(UUID uuid) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).uuid().equals(uuid)) return i + 1;
        }
        return -1;
    }
}
