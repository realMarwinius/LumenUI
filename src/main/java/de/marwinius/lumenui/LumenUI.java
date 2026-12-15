package de.marwinius.lumenui;

import de.marwinius.lumenui.chest.ChestScreens;
import de.marwinius.lumenui.data.Leaderboard;
import de.marwinius.lumenui.data.PlayerData;
import de.marwinius.lumenui.data.Quests;
import de.marwinius.lumenui.data.Shop;
import de.marwinius.lumenui.data.Wallet;
import de.marwinius.lumenui.dialog.DialogScreens;
import de.marwinius.lumenui.holo.HoloManager;
import de.marwinius.lumenui.holo.HoloSession;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;

public final class LumenUI extends JavaPlugin {

    private Settings settings;
    private PlayerData data;
    private Wallet wallet;
    private Shop shop;
    private Quests quests;
    private Leaderboard leaderboard;
    private HoloManager holo;
    private ChestScreens chest;
    private DialogScreens dialogs;
    private PackManager packs;
    private BukkitTask leaderboardTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveIfMissing("shop.yml");
        saveIfMissing("quests.yml");

        data = new PlayerData(this);
        holo = new HoloManager(this);
        chest = new ChestScreens(this);
        dialogs = new DialogScreens(this);
        packs = new PackManager(this);
        load();

        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        LumenCommand cmd = new LumenCommand(this);
        PluginCommand pc = getCommand("lumenui");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        getServer().getScheduler().runTaskTimer(this, holo::tick, 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (holo != null) holo.closeAll();
    }

    /** (Re)reads config.yml, shop.yml and quests.yml. */
    public void load() {
        reloadConfig();
        settings = new Settings(getConfig());
        packs.load();
        wallet = Wallet.create(data, settings.startingCoins, getLogger());
        shop = new Shop(new File(getDataFolder(), "shop.yml"), getLogger());
        quests = new Quests(new File(getDataFolder(), "quests.yml"), data, getLogger());
        leaderboard = new Leaderboard(settings.leaderboardStat);
        if (leaderboardTask != null) leaderboardTask.cancel();
        long period = settings.leaderboardRefreshMinutes * 60L * 20L;
        leaderboardTask = getServer().getScheduler().runTaskTimer(this, leaderboard::refresh, 20L, period);
    }

    /**
     * Opens a screen in the right kind of menu for this player:
     * <ul>
     *   <li>Bedrock: as set in bedrock.mode (dialog becomes a Bedrock form through Geyser)</li>
     *   <li>Java client older than 1.21.6 (via ViaVersion): chest menu, because it can't show dialogs</li>
     *   <li>everyone else: dialog screen, or the floating menu if menu-type is FLOATING</li>
     * </ul>
     */
    public void open(Player p, HoloSession.Screen screen) {
        holo.close(p);
        if (Bedrock.is(p)) {
            switch (settings.bedrockMode) {
                case CHEST -> chest.open(p, screen);
                case FLOATING -> holo.open(p, screen);
                default -> dialogs.open(p, screen);
            }
            return;
        }
        if (!ClientVersion.supportsDialogs(p)) {
            chest.open(p, screen);
            return;
        }
        if (settings.menuType == Settings.MenuType.FLOATING) {
            holo.open(p, screen);
        } else {
            dialogs.open(p, screen);
        }
    }

    private void saveIfMissing(String name) {
        if (!new File(getDataFolder(), name).exists()) saveResource(name, false);
    }

    public Settings settings() {
        return settings;
    }

    public PlayerData data() {
        return data;
    }

    public Wallet wallet() {
        return wallet;
    }

    public Shop shop() {
        return shop;
    }

    public Quests quests() {
        return quests;
    }

    public Leaderboard leaderboard() {
        return leaderboard;
    }

    public HoloManager holo() {
        return holo;
    }

    public PackManager packs() {
        return packs;
    }

    public ChestScreens chest() {
        return chest;
    }
}
