package de.marwinius.lumenui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Finds out which Minecraft version a player's client is on, through ViaVersion if it is installed.
 * Without ViaVersion every player is on the server's own version.
 */
final class ClientVersion {

    /** Protocol number of Minecraft 1.21.6, the first version with dialog screens. */
    static final int DIALOGS = 771;

    private static boolean looked;
    private static Object api;
    private static Method protocolVersion; // ViaVersion 5: getPlayerProtocolVersion(UUID) -> ProtocolVersion
    private static Method playerVersion;   // older: getPlayerVersion(UUID) -> int

    private ClientVersion() {
    }

    /** True if this player's client can show dialog screens. */
    static boolean supportsDialogs(Player p) {
        int v = protocol(p.getUniqueId());
        return v < 0 || v >= DIALOGS;
    }

    /** The client's protocol number, or -1 if unknown (no ViaVersion: same as the server). */
    static int protocol(UUID id) {
        if (!looked) {
            looked = true;
            if (Bukkit.getPluginManager().getPlugin("ViaVersion") != null) {
                try {
                    Class<?> via = Class.forName("com.viaversion.viaversion.api.Via");
                    api = via.getMethod("getAPI").invoke(null);
                    try {
                        protocolVersion = api.getClass().getMethod("getPlayerProtocolVersion", UUID.class);
                    } catch (NoSuchMethodException e) {
                        playerVersion = api.getClass().getMethod("getPlayerVersion", UUID.class);
                    }
                } catch (Throwable t) {
                    api = null;
                }
            }
        }
        if (api == null) return -1;
        try {
            if (protocolVersion != null) {
                Object pv = protocolVersion.invoke(api, id);
                return (int) pv.getClass().getMethod("getVersion").invoke(pv);
            }
            return (int) playerVersion.invoke(api, id);
        } catch (Throwable t) {
            return -1;
        }
    }
}
