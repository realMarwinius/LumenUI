package de.marwinius.lumenui;

import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Sends the LumenUI resource pack and remembers who loaded it. Players with the pack get the
 * styled menus; everyone else (declined, failed, Bedrock) keeps the plain ones.
 *
 * The pack is downloaded once on startup to work out its SHA-1, so the hash always matches
 * whatever is currently hosted (GitHub release by default).
 */
public final class PackManager {

    /** Fixed ID: a new version replaces the old one on the client instead of stacking. */
    public static final UUID PACK_ID = UUID.nameUUIDFromBytes("lumenui-resource-pack".getBytes(StandardCharsets.UTF_8));

    /** The pack of the PackManager plugin, which contains ours. */
    public static final UUID MERGED_PACK_ID = UUID.nameUUIDFromBytes("packmanager:merged".getBytes(StandardCharsets.UTF_8));

    private final LumenUI plugin;
    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();
    private volatile String url;
    private volatile String sha1;

    PackManager(LumenUI plugin) {
        this.plugin = plugin;
    }

    /** Reads the config and, if enabled, fetches the pack in the background to get its hash. */
    void load() {
        url = null;
        sha1 = null;
        // PackManager takes the pack out of this jar and sends it merged with the packs of the other plugins.
        if (Bukkit.getPluginManager().getPlugin("PackManager") != null) {
            plugin.getLogger().info("Resource pack: sent by PackManager.");
            return;
        }
        ConfigurationSection c = section();
        if (!c.getBoolean("enabled", true)) return;
        String packUrl = c.getString("url", "").trim();
        if (packUrl.isEmpty()) return;

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HttpClient client = HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.ALWAYS)
                        .connectTimeout(Duration.ofSeconds(15))
                        .build();
                HttpResponse<byte[]> res = client.send(
                        HttpRequest.newBuilder(URI.create(packUrl)).timeout(Duration.ofSeconds(60)).GET().build(),
                        HttpResponse.BodyHandlers.ofByteArray());
                if (res.statusCode() != 200) {
                    plugin.getLogger().warning("Could not download the resource pack (HTTP " + res.statusCode()
                            + "). Is the GitHub repo public? " + packUrl);
                    return;
                }
                String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(res.body()));
                Bukkit.getScheduler().runTask(plugin, () -> {
                    url = packUrl;
                    sha1 = hash;
                    plugin.getLogger().info("Resource pack ready (" + res.body().length / 1024 + " KB, sha1 " + hash + ")");
                    Bukkit.getOnlinePlayers().forEach(this::send);
                });
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Could not download the resource pack: " + packUrl, e);
            }
        });
    }

    public void send(Player p) {
        if (url == null || sha1 == null) return;
        if (Bedrock.is(p)) return; // Geyser can't use Java packs
        ConfigurationSection c = section();
        p.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(url), sha1))
                .required(c.getBoolean("required", false))
                .replace(false)
                .prompt(MiniMessage.miniMessage().deserialize(c.getString("prompt", "")))
                .build());
    }

    public boolean hasPack(Player p) {
        return loaded.contains(p.getUniqueId());
    }

    void setLoaded(UUID player, boolean value) {
        if (value) loaded.add(player);
        else loaded.remove(player);
    }

    private ConfigurationSection section() {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("resource-pack");
        return c != null ? c : plugin.getConfig().createSection("resource-pack");
    }
}
