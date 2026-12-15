package de.marwinius.lumenui.holo;

import de.marwinius.lumenui.LumenUI;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Keeps track of open floating menus and ticks them. */
public final class HoloManager {

    private final LumenUI plugin;
    private final Map<UUID, HoloSession> sessions = new HashMap<>();

    public HoloManager(LumenUI plugin) {
        this.plugin = plugin;
    }

    public HoloSession open(Player player, HoloSession.Screen screen) {
        close(player);
        HoloSession s = new HoloSession(plugin, player);
        sessions.put(player.getUniqueId(), s);
        s.open(screen);
        return s;
    }

    public HoloSession get(Player player) {
        return sessions.get(player.getUniqueId());
    }

    public void close(Player player) {
        HoloSession s = sessions.get(player.getUniqueId());
        if (s != null) s.close();
    }

    public void closeAll() {
        new ArrayList<>(sessions.values()).forEach(HoloSession::close);
        sessions.clear();
    }

    void forget(HoloSession s) {
        sessions.remove(s.player().getUniqueId(), s);
    }

    public void tick() {
        for (HoloSession s : new ArrayList<>(sessions.values())) {
            if (!s.isClosed()) s.tick();
        }
    }
}
