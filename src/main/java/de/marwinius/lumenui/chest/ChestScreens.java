package de.marwinius.lumenui.chest;

import de.marwinius.lumenui.LumenUI;
import de.marwinius.lumenui.data.Leaderboard;
import de.marwinius.lumenui.data.Quests;
import de.marwinius.lumenui.data.Shop;
import de.marwinius.lumenui.holo.HoloSession.Screen;
import de.marwinius.lumenui.holo.Theme;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;

/** The same screens as the floating menu, as chest GUIs (Bedrock fallback, or /lumenui chest). */
public final class ChestScreens {

    private static final int WHITE = 0xFFFFFF;
    private static final int GOLD = 0xF2B84B;
    private static final int GREEN = 0x7EE08A;
    private static final int GRAY = 0xAAAAAA;

    private final LumenUI plugin;

    public ChestScreens(LumenUI plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, Screen screen) {
        ChestMenu menu = switch (screen) {
            case HOME -> home(p);
            case QUESTS -> quests(p);
            case LEADERBOARD -> leaderboard(p);
            case SETTINGS -> settings(p);
            case SHOP -> shop(p, 0, 0);
        };
        p.openInventory(menu.getInventory());
    }

    private void go(Player p, ChestMenu menu) {
        p.playSound(p.getLocation(), plugin.settings().clickSound, 0.6f, 1.2f);
        p.openInventory(menu.getInventory());
    }

    private void back(ChestMenu m, int slot, Player p) {
        m.set(slot, ChestMenu.item(Material.ARROW, "Back", WHITE), () -> go(p, home(p)));
    }

    private String money(Player p) {
        return Shop.money(plugin.wallet().balance(p)) + " " + plugin.settings().currency;
    }

    private ChestMenu home(Player p) {
        ChestMenu m = new ChestMenu(3, "Lumen");
        int ready = plugin.quests().readyCount(p);
        int rank = plugin.leaderboard().rankOf(p.getUniqueId());
        m.set(4, ChestMenu.item(Material.SUNFLOWER, "Balance", GOLD, money(p)), null);
        m.set(10, ChestMenu.item(Material.EMERALD, "Shop", GREEN, "Buy blocks, tools and more"), () -> go(p, shop(p, 0, 0)));
        m.set(12, ChestMenu.item(Material.WRITABLE_BOOK, "Quests", WHITE,
                ready > 0 ? ready + " rewards ready" : "No rewards ready yet"), () -> go(p, quests(p)));
        m.set(14, ChestMenu.item(Material.GOLDEN_HELMET, "Leaderboard", GOLD,
                rank > 0 ? "You are #" + rank : "Not ranked yet"), () -> go(p, leaderboard(p)));
        m.set(16, ChestMenu.item(Material.COMPARATOR, "Settings", WHITE), () -> go(p, settings(p)));
        return m;
    }

    private ChestMenu quests(Player p) {
        ChestMenu m = new ChestMenu(3, "Quests");
        List<Quests.Quest> all = plugin.quests().all();
        for (int i = 0; i < all.size() && i < 18; i++) {
            Quests.Quest q = all.get(i);
            long progress = plugin.quests().progress(p, q);
            boolean claimed = plugin.quests().claimed(p, q);
            boolean done = progress >= q.goal();
            String state = claimed ? "Claimed" : done ? "Click to claim!" : "In progress";
            Material icon = claimed ? Material.BOOK : done ? Material.ENCHANTED_BOOK : Material.WRITABLE_BOOK;
            m.set(i, ChestMenu.item(icon, q.name(), done && !claimed ? GREEN : WHITE,
                    q.countText(progress), bar(progress, q.goal()), "Reward: " + q.rewardText(), state), () -> {
                if (plugin.quests().claim(p, q, plugin.wallet())) {
                    p.sendMessage(Component.text("Quest complete: " + q.name(), TextColor.color(GREEN)));
                    p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                    go(p, quests(p));
                }
            });
        }
        back(m, 22, p);
        return m;
    }

    private static String bar(long progress, long goal) {
        int filled = (int) Math.round(Math.min(1.0, progress / (double) goal) * 20);
        return "■".repeat(filled) + "□".repeat(20 - filled);
    }

    private ChestMenu leaderboard(Player p) {
        ChestMenu m = new ChestMenu(6, "Leaderboard");
        List<Leaderboard.Entry> list = plugin.leaderboard().entries();
        String label = plugin.settings().leaderboardLabel;
        for (int i = 0; i < list.size() && i < 45; i++) {
            Leaderboard.Entry e = list.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            if (head.getItemMeta() instanceof SkullMeta meta) {
                meta.setOwningPlayer(Bukkit.getOfflinePlayer(e.uuid()));
                head.setItemMeta(meta);
            }
            m.set(i, ChestMenu.item(head, Component.text("#" + (i + 1) + " " + e.name(),
                    TextColor.color(i < 3 ? GOLD : WHITE)), e.value() + " " + label), null);
        }
        back(m, 49, p);
        return m;
    }

    private ChestMenu settings(Player p) {
        ChestMenu m = new ChestMenu(3, "Settings");
        Theme current = plugin.data().theme(p, plugin.settings().defaultTheme);
        Material[] icons = {Material.BLACK_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE, Material.GRAY_STAINED_GLASS_PANE};
        int slot = 11;
        Theme[] themes = Theme.values();
        for (int i = 0; i < themes.length; i++) {
            Theme t = themes[i];
            m.set(slot, ChestMenu.item(icons[i % icons.length], "Panel style: " + t.displayName,
                    t == current ? GREEN : WHITE, t == current ? "Selected" : "Click to select",
                    "Used for the floating menu"), () -> {
                plugin.data().setTheme(p, t);
                go(p, settings(p));
            });
            slot += 2;
        }
        back(m, 22, p);
        return m;
    }

    private ChestMenu shop(Player p, int category, int page) {
        ChestMenu m = new ChestMenu(6, "Shop");
        List<Shop.Category> cats = plugin.shop().categories();
        for (int i = 0; i < cats.size() && i < 9; i++) {
            int idx = i;
            m.set(i, ChestMenu.item(i == category ? Material.LIME_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE,
                    cats.get(i).name(), i == category ? GREEN : WHITE), () -> go(p, shop(p, idx, 0)));
        }
        if (!cats.isEmpty()) {
            List<Shop.Item> items = cats.get(Math.min(category, cats.size() - 1)).items();
            int perPage = 36;
            for (int i = 0; i < perPage; i++) {
                int idx = page * perPage + i;
                if (idx >= items.size()) break;
                Shop.Item item = items.get(idx);
                m.set(9 + i, ChestMenu.item(item.icon(), item.name().colorIfAbsent(TextColor.color(WHITE)),
                        "x" + item.amount(), Shop.money(item.price()) + " " + plugin.settings().currency, "Click to buy"),
                        () -> go(p, confirm(p, item, category, page)));
            }
            if (page > 0) m.set(48, ChestMenu.item(Material.ARROW, "Previous page", WHITE), () -> go(p, shop(p, category, page - 1)));
            if ((page + 1) * perPage < items.size()) m.set(50, ChestMenu.item(Material.ARROW, "Next page", WHITE), () -> go(p, shop(p, category, page + 1)));
        }
        back(m, 45, p);
        m.set(49, ChestMenu.item(Material.SUNFLOWER, "Balance", GOLD, money(p)), null);
        return m;
    }

    private ChestMenu confirm(Player p, Shop.Item item, int category, int page) {
        ChestMenu m = new ChestMenu(3, "Confirm purchase");
        String cur = plugin.settings().currency;
        m.set(11, ChestMenu.item(Material.RED_STAINED_GLASS_PANE, "Cancel", 0xFF8A7A), () -> go(p, shop(p, category, page)));
        m.set(13, ChestMenu.item(item.icon(), item.name().colorIfAbsent(TextColor.color(WHITE)),
                "x" + item.amount(), Shop.money(item.price()) + " " + cur, "Balance: " + money(p)), null);
        m.set(15, ChestMenu.item(Material.LIME_STAINED_GLASS_PANE, "Buy", GREEN), () -> {
            Shop.Result r = plugin.shop().buy(p, item, plugin.wallet());
            if (r == Shop.Result.OK) {
                p.sendMessage(Component.text("Bought ", TextColor.color(GREEN)).append(item.name())
                        .append(Component.text(" x" + item.amount())));
            } else {
                p.sendMessage(Component.text("You can't afford that.", TextColor.color(0xFF8A7A)));
            }
            go(p, shop(p, category, page));
        });
        return m;
    }
}
