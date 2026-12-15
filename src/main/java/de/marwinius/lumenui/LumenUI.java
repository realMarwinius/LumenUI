package de.marwinius.lumenui;

import de.marwinius.lumenui.chest.ChestScreens;
import de.marwinius.lumenui.data.Leaderboard;
import de.marwinius.lumenui.data.PlayerData;
import de.marwinius.lumenui.data.Quests;
import de.marwinius.lumenui.data.Shop;
import de.marwinius.lumenui.data.Wallet;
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
    private BukkitTask leaderboardTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveIfMissing("shop.yml");
        saveIfMissing("quests.yml");

        data = new PlayerData(this);
        holo = new HoloManager(this);
        chest = new ChestScreens(this);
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
        wallet = Wallet.create(data, settings.startingCoins, getLogger());
        shop = new Shop(new File(getDataFolder(), "shop.yml"), getLogger());
        quests = new Quests(new File(getDataFolder(), "quests.yml"), data, getLogger());
        leaderboard = new Leaderboard(settings.leaderboardStat);
        if (leaderboardTask != null) leaderboardTask.cancel();
        long period = settings.leaderboardRefreshMinutes * 60L * 20L;
        leaderboardTask = getServer().getScheduler().runTaskTimer(this, leaderboard::refresh, 20L, period);
    }

    /** Opens a screen: floating for Java players, a chest menu for Bedrock players (unless bedrock.mode is HOLO). */
    public void open(Player p, HoloSession.Screen screen) {
        if (!settings.bedrockHolo && Bedrock.is(p)) {
            chest.open(p, screen);
        } else {
            holo.open(p, screen);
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

    public ChestScreens chest() {
        return chest;
    }
}
