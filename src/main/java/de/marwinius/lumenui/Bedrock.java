package de.marwinius.lumenui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;

/** Detects Bedrock players joined through Geyser + Floodgate, without a compile dependency on Floodgate. */
final class Bedrock {

    private static Object api;
    private static Method isFloodgatePlayer;
    private static boolean looked;

    private Bedrock() {
    }

    static boolean is(Player p) {
        UUID id = p.getUniqueId();
        // Floodgate's default Bedrock UUIDs have the upper 64 bits set to zero.
        if (id.getMostSignificantBits() == 0) return true;
        if (!looked) {
            looked = true;
            if (Bukkit.getPluginManager().getPlugin("floodgate") != null) {
                try {
                    Class<?> c = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                    api = c.getMethod("getInstance").invoke(null);
                    isFloodgatePlayer = c.getMethod("isFloodgatePlayer", UUID.class);
                } catch (Throwable ignored) {
                    api = null;
                }
            }
        }
        if (api == null) return false;
        try {
            return (boolean) isFloodgatePlayer.invoke(api, id);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
