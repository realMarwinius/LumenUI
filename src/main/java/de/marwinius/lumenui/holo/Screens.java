package de.marwinius.lumenui.holo;

import de.marwinius.lumenui.LumenUI;
import de.marwinius.lumenui.data.Leaderboard;
import de.marwinius.lumenui.data.Quests;
import de.marwinius.lumenui.data.Shop;
import de.marwinius.lumenui.holo.Canvas.Align;
import de.marwinius.lumenui.holo.HoloSession.Screen;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * Layout of every floating screen, in panel pixels (760 x 540), matching the mockup.
 * Layers: 0 panel, 1 lines, 2 tiles/buttons, 3-4 bars, 5 text and icons, 20+ pop-up.
 */
final class Screens {

    private static final int GREEN = 0x7EE08A;
    private static final int GREEN_DARK = 0x10240F;
    private static final int RED = 0xFF8A7A;

    private Screens() {
    }

    static Canvas build(HoloSession s) {
        LumenUI plugin = s.plugin();
        Theme t = plugin.data().theme(s.player(), plugin.settings().defaultTheme);
        Canvas c = new Canvas(plugin.settings().textUnit);

        // Dim the world behind the panel so it reads as an opened menu, not a sign in the world.
        int dim = plugin.settings().backdropAlpha;
        if (dim > 0) c.rect(-1620, -1230, 4000, 3000, Color.fromARGB(dim, 0, 0, 0), -2);
        c.rect(0, 0, Frame.WIDTH, Frame.HEIGHT, t.panel, 0);
        c.rect(0, 66, Frame.WIDTH, 2, line(t), 1);
        c.rect(0, 500, Frame.WIDTH, 2, line(t), 1);

        if (s.screen == Screen.SHOP) {
            shopHeader(s, c, t);
            shop(s, c, t);
        } else {
            header(s, c, t);
            switch (s.screen) {
                case HOME -> home(s, c, t);
                case QUESTS -> quests(s, c, t);
                case LEADERBOARD -> leaderboard(s, c, t);
                case SETTINGS -> settings(s, c, t);
                default -> {
                }
            }
        }

        c.text("Look to aim · Left-click to select", 20, 527, 13, t.subText, Align.LEFT, false, t.shadow, 5);
        c.text("Sneak to close", 740, 527, 13, t.subText, Align.RIGHT, false, t.shadow, 5);
        return c;
    }

    // ---------------------------------------------------------------- header

    private static void header(HoloSession s, Canvas c, Theme t) {
        c.text("LUMEN", 20, 46, 26, t.accent.asRGB(), Align.LEFT, true, t.shadow, 5);
        double x = 132;
        Object[][] tabs = {{"Home", Screen.HOME}, {"Quests", Screen.QUESTS},
                {"Leaderboard", Screen.LEADERBOARD}, {"Settings", Screen.SETTINGS}};
        for (Object[] tab : tabs) {
            String label = (String) tab[0];
            Screen target = (Screen) tab[1];
            boolean active = s.screen == target;
            double w = c.textWidth(label, 15, false) + 28;
            c.button(x, 16, w, 36, active ? t.accent : t.tile, active ? t.accent : t.tileHover, 2,
                    () -> s.open(target));
            c.text(label, x + w / 2, 41, 15, active ? t.onAccent : t.text, Align.CENTER, false, t.shadow && !active, 5);
            x += w + 6;
        }
        closeButton(s, c, t);
    }

    private static void closeButton(HoloSession s, Canvas c, Theme t) {
        c.button(704, 16, 36, 36, Color.fromARGB(200, 90, 30, 30), Color.fromARGB(255, 170, 50, 50), 2, s::close);
        c.text("✕", 722, 42, 18, 0xFFB4A8, Align.CENTER, false, t.shadow, 5);
    }

    // ---------------------------------------------------------------- home

    private static void home(HoloSession s, Canvas c, Theme t) {
        LumenUI plugin = s.plugin();
        Player p = s.player();
        String balance = Shop.money(plugin.wallet().balance(p)) + " " + plugin.settings().currency;
        c.text("Welcome back, " + p.getName() + " · Balance " + balance, 24, 98, 15, t.subText, Align.LEFT, false, t.shadow, 5);

        int ready = plugin.quests().readyCount(p);
        int rank = plugin.leaderboard().rankOf(p.getUniqueId());
        Theme current = plugin.data().theme(p, plugin.settings().defaultTheme);

        tile(c, t, 24, 112, Material.EMERALD, "Shop", "Buy blocks, tools and more",
                () -> s.open(Screen.SHOP));
        tile(c, t, 387, 112, Material.WRITABLE_BOOK, "Quests",
                ready > 0 ? ready + (ready == 1 ? " reward ready" : " rewards ready") : "No rewards ready yet",
                () -> s.open(Screen.QUESTS));
        tile(c, t, 24, 306, Material.GOLDEN_HELMET, "Leaderboard",
                rank > 0 ? "You are #" + rank : "Not ranked yet",
                () -> s.open(Screen.LEADERBOARD));
        tile(c, t, 387, 306, Material.COMPARATOR, "Settings", "Panel style: " + current.displayName,
                () -> s.open(Screen.SETTINGS));
    }

    private static void tile(Canvas c, Theme t, double x, double y, Material icon, String title, String sub, Runnable action) {
        double w = 349, h = 180;
        c.button(x, y, w, h, t.tile, t.tileHover, 2, action);
        c.item(new ItemStack(icon), x + 72, y + h / 2, 76, 5);
        c.text(title, x + 132, y + h / 2 - 2, 26, t.text, Align.LEFT, true, t.shadow, 5);
        c.text(sub, x + 132, y + h / 2 + 28, 15, t.subText, Align.LEFT, false, t.shadow, 5);
    }

    // ---------------------------------------------------------------- quests

    private static void quests(HoloSession s, Canvas c, Theme t) {
        LumenUI plugin = s.plugin();
        Player p = s.player();
        List<Quests.Quest> all = plugin.quests().all();
        if (all.isEmpty()) {
            c.text("No quests set up yet.", 380, 290, 18, t.subText, Align.CENTER, false, t.shadow, 5);
            return;
        }
        int perPage = 4;
        int pages = (all.size() + perPage - 1) / perPage;
        s.page = Math.min(s.page, pages - 1);
        for (int i = 0; i < perPage; i++) {
            int idx = s.page * perPage + i;
            if (idx >= all.size()) break;
            Quests.Quest q = all.get(idx);
            double y = 82 + i * 104;
            long progress = plugin.quests().progress(p, q);
            boolean done = progress >= q.goal();
            boolean claimed = plugin.quests().claimed(p, q);
            double pct = Math.min(1.0, progress / (double) q.goal());

            c.rect(24, y, 712, 96, t.tile, 2);
            c.text(q.name(), 40, y + 32, 18, t.text, Align.LEFT, true, t.shadow, 5);
            c.text(q.countText(progress), 590, y + 32, 14, t.subText, Align.RIGHT, false, t.shadow, 5);
            c.rect(40, y + 44, 550, 12, barBack(t), 3);
            if (pct > 0) c.rect(40, y + 44, 550 * pct, 12, done ? rgb(GREEN) : t.accent, 4);
            c.text("Reward: " + q.rewardText(), 40, y + 80, 13, t.subText, Align.LEFT, false, t.shadow, 5);

            if (claimed) {
                c.rect(612, y + 24, 108, 48, t.tile, 3);
                c.text("Claimed", 666, y + 54, 16, t.subText, Align.CENTER, false, t.shadow, 5);
            } else if (done) {
                c.button(612, y + 24, 108, 48, rgb(GREEN), Color.fromARGB(255, 160, 240, 170), 3, () -> {
                    if (plugin.quests().claim(p, q, plugin.wallet())) {
                        p.sendMessage(Component.text("Quest complete: " + q.name() + " (" + q.rewardText() + ")",
                                TextColor.color(GREEN)));
                        p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                    }
                    s.render();
                });
                c.text("Claim", 666, y + 54, 16, GREEN_DARK, Align.CENTER, true, false, 5);
            } else {
                c.rect(612, y + 24, 108, 48, t.tile, 3);
                c.text("Locked", 666, y + 54, 16, t.subText, Align.CENTER, false, t.shadow, 5);
            }
        }
        pager(c, t, s.page, pages, page -> {
            s.page = page;
            s.render();
        });
    }

    // ---------------------------------------------------------------- leaderboard

    private static void leaderboard(HoloSession s, Canvas c, Theme t) {
        LumenUI plugin = s.plugin();
        Player p = s.player();
        List<Leaderboard.Entry> list = plugin.leaderboard().entries();
        String label = plugin.settings().leaderboardLabel;
        if (list.isEmpty()) {
            c.text("Nobody ranked yet.", 380, 290, 18, t.subText, Align.CENTER, false, t.shadow, 5);
            return;
        }

        // podium: 2nd, 1st, 3rd
        int[] order = {1, 0, 2};
        int[] heights = {130, 90, 64};
        int[] colors = {0xF2B84B, 0xC9D1D9, 0xD39A6A};
        for (int col = 0; col < 3; col++) {
            int rank = order[col];
            if (rank >= list.size()) continue;
            Leaderboard.Entry e = list.get(rank);
            double x = 24 + col * 115;
            int h = heights[rank];
            double top = 486 - h;
            c.rect(x, top, 100, h, rgb(colors[rank]), 2);
            c.text(String.valueOf(rank + 1), x + 50, top + 40, 30, 0x1A1408, Align.CENTER, true, false, 5);
            c.text(e.value() + " " + label, x + 50, top + 58, 11, 0x1A1408, Align.CENTER, false, false, 5);
            c.text(e.name(), x + 50, top - 8, 14, t.text, Align.CENTER, false, t.shadow, 5);
            c.item(head(e), x + 50, top - 58, 60, 5);
        }

        // ranks 4+ on the right
        int perPage = 7;
        int rest = Math.max(0, list.size() - 3);
        int pages = Math.max(1, (rest + perPage - 1) / perPage);
        s.page = Math.min(s.page, pages - 1);
        for (int i = 0; i < perPage; i++) {
            int idx = 3 + s.page * perPage + i;
            if (idx >= list.size()) break;
            Leaderboard.Entry e = list.get(idx);
            boolean me = e.uuid().equals(p.getUniqueId());
            double y = 84 + i * 48;
            c.rect(380, y, 356, 40, me ? t.tileHover : t.tile, 2);
            c.text("#" + (idx + 1), 392, y + 27, 16, t.subText, Align.LEFT, false, t.shadow, 5);
            c.text(e.name(), 444, y + 27, 16, t.text, Align.LEFT, me, t.shadow, 5);
            c.text(e.value() + " " + label, 724, y + 27, 16, t.text, Align.RIGHT, false, t.shadow, 5);
        }
        int myRank = plugin.leaderboard().rankOf(p.getUniqueId());
        if (myRank > 0) {
            c.text("Your rank: #" + myRank, 380, 470, 15, t.accent.asRGB(), Align.LEFT, true, t.shadow, 5);
        }
        pager(c, t, s.page, pages, page -> {
            s.page = page;
            s.render();
        });
    }

    private static ItemStack head(Leaderboard.Entry e) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(Bukkit.getOfflinePlayer(e.uuid()));
            head.setItemMeta(meta);
        }
        return head;
    }

    // ---------------------------------------------------------------- settings

    private static void settings(HoloSession s, Canvas c, Theme t) {
        LumenUI plugin = s.plugin();
        Player p = s.player();
        c.text("Panel style", 40, 132, 20, t.text, Align.LEFT, true, t.shadow, 5);
        double x = 220;
        for (Theme option : Theme.values()) {
            boolean active = option == t;
            c.button(x, 100, 120, 48, active ? t.accent : t.tile, active ? t.accent : t.tileHover, 2, () -> {
                plugin.data().setTheme(p, option);
                s.render();
            });
            c.text(option.displayName, x + 60, 131, 16, active ? t.onAccent : t.text, Align.CENTER, active, t.shadow && !active, 5);
            x += 132;
        }
        c.text("Saved for you. Changes every LumenUI menu.", 40, 196, 14, t.subText, Align.LEFT, false, t.shadow, 5);
    }

    // ---------------------------------------------------------------- shop

    private static void shopHeader(HoloSession s, Canvas c, Theme t) {
        LumenUI plugin = s.plugin();
        List<Shop.Category> cats = plugin.shop().categories();

        c.button(16, 16, 80, 36, t.tile, t.tileHover, 2, () -> s.open(Screen.HOME));
        c.text("◀ Back", 56, 41, 15, t.text, Align.CENTER, false, t.shadow, 5);
        c.text("SHOP", 110, 45, 24, t.accent.asRGB(), Align.LEFT, true, t.shadow, 5);

        String bal = Shop.money(plugin.wallet().balance(s.player())) + " " + plugin.settings().currency;
        double bw = c.textWidth(bal, 15, false) + 24;
        c.rect(740 - bw, 16, bw, 36, t.tile, 2);
        c.text(bal, 740 - bw / 2, 41, 15, t.accent.asRGB(), Align.CENTER, false, t.shadow, 5);

        double x = 196;
        double maxX = 740 - bw - 8;
        for (int i = 0; i < cats.size(); i++) {
            Shop.Category cat = cats.get(i);
            int idx = i;
            boolean active = s.shopCategory == i;
            double w = c.textWidth(cat.name(), 15, false) + 24;
            if (x + w > maxX) break;
            c.button(x, 16, w, 36, active ? t.accent : t.tile, active ? t.accent : t.tileHover, 2, () -> {
                s.shopCategory = idx;
                s.page = 0;
                s.confirm = null;
                s.render();
            });
            c.text(cat.name(), x + w / 2, 41, 15, active ? t.onAccent : t.text, Align.CENTER, false, t.shadow && !active, 5);
            x += w + 6;
        }
    }

    private static void shop(HoloSession s, Canvas c, Theme t) {
        LumenUI plugin = s.plugin();
        Player p = s.player();
        List<Shop.Category> cats = plugin.shop().categories();
        if (cats.isEmpty()) {
            c.text("The shop is empty. Add items in shop.yml.", 380, 290, 18, t.subText, Align.CENTER, false, t.shadow, 5);
            return;
        }
        s.shopCategory = Math.min(s.shopCategory, cats.size() - 1);
        List<Shop.Item> items = cats.get(s.shopCategory).items();
        String cur = plugin.settings().currency;

        int perPage = 8;
        int pages = Math.max(1, (items.size() + perPage - 1) / perPage);
        s.page = Math.min(s.page, pages - 1);
        double cw = 169, ch = 200;
        for (int i = 0; i < perPage; i++) {
            int idx = s.page * perPage + i;
            if (idx >= items.size()) break;
            Shop.Item item = items.get(idx);
            double x = 24 + (i % 4) * (cw + 12);
            double y = 82 + (i / 4) * (ch + 12);
            c.button(x, y, cw, ch, t.tile, t.tileHover, 2, () -> {
                s.confirm = item;
                s.render();
            });
            c.item(item.icon(), x + cw / 2, y + 62, 64, 5);
            c.text(name(item, t), x + cw / 2, y + 128, 16, Align.CENTER, t.shadow, 5);
            c.text("x" + item.amount(), x + cw / 2, y + 150, 13, t.subText, Align.CENTER, false, t.shadow, 5);
            c.text(Shop.money(item.price()) + " " + cur, x + cw / 2, y + 178, 16, t.accent.asRGB(), Align.CENTER, false, t.shadow, 5);
        }
        pager(c, t, s.page, pages, page -> {
            s.page = page;
            s.render();
        });

        if (s.confirm != null) confirm(s, c, t, s.confirm);
    }

    private static void confirm(HoloSession s, Canvas c, Theme t, Shop.Item item) {
        LumenUI plugin = s.plugin();
        Player p = s.player();
        String cur = plugin.settings().currency;
        double balance = plugin.wallet().balance(p);
        boolean affordable = balance >= item.price();

        c.beginModal();
        c.rect(0, 0, Frame.WIDTH, Frame.HEIGHT, Color.fromARGB(110, 0, 0, 0), 20);
        Color popup = t == Theme.VANILLA ? Color.fromARGB(255, 198, 198, 198) : Color.fromARGB(245, 20, 18, 14);
        c.rect(206, 136, 348, 268, t.accent, 21);
        c.rect(210, 140, 340, 260, popup, 22);
        c.text("CONFIRM PURCHASE", 380, 172, 13, t.subText, Align.CENTER, false, t.shadow, 25);
        c.item(item.icon(), 380, 220, 64, 25);
        c.text(name(item, t).append(Component.text(" · x" + item.amount())).decoration(TextDecoration.BOLD, true),
                380, 288, 20, Align.CENTER, t.shadow, 25);
        String after = affordable ? "left after: " + Shop.money(balance - item.price()) + " " + cur : "Not enough money";
        c.text(Shop.money(item.price()) + " " + cur + " · " + after, 380, 316, 15,
                affordable ? t.accent.asRGB() : RED, Align.CENTER, false, t.shadow, 25);

        c.button(230, 336, 145, 46, t.tile, t.tileHover, 23, () -> {
            s.confirm = null;
            s.render();
        });
        c.text("Cancel", 302.5, 365, 17, t.text, Align.CENTER, false, t.shadow, 25);

        if (affordable) {
            c.button(385, 336, 145, 46, rgb(GREEN), Color.fromARGB(255, 160, 240, 170), 23, () -> {
                Shop.Result r = plugin.shop().buy(p, item, plugin.wallet());
                if (r == Shop.Result.OK) {
                    p.sendMessage(Component.text("Bought ", TextColor.color(GREEN)).append(item.name())
                            .append(Component.text(" x" + item.amount() + " for " + Shop.money(item.price()) + " " + cur)));
                    p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
                } else {
                    p.sendMessage(Component.text("You can't afford that.", TextColor.color(RED)));
                }
                s.confirm = null;
                s.render();
            });
            c.text("Buy", 457.5, 365, 17, GREEN_DARK, Align.CENTER, true, false, 25);
        } else {
            c.rect(385, 336, 145, 46, t.tile, 23);
            c.text("Buy", 457.5, 365, 17, t.subText, Align.CENTER, false, t.shadow, 25);
        }
    }

    // ---------------------------------------------------------------- helpers

    private static void pager(Canvas c, Theme t, int page, int pages, IntConsumer go) {
        if (pages <= 1) return;
        if (page > 0) {
            c.button(300, 506, 44, 28, t.tile, t.tileHover, 2, () -> go.accept(page - 1));
            c.text("◀", 322, 527, 14, t.text, Align.CENTER, false, t.shadow, 5);
        }
        c.text((page + 1) + " / " + pages, 380, 527, 13, t.subText, Align.CENTER, false, t.shadow, 5);
        if (page < pages - 1) {
            c.button(416, 506, 44, 28, t.tile, t.tileHover, 2, () -> go.accept(page + 1));
            c.text("▶", 438, 527, 14, t.text, Align.CENTER, false, t.shadow, 5);
        }
    }

    private static Component name(Shop.Item item, Theme t) {
        return item.name().colorIfAbsent(TextColor.color(t.text));
    }

    private static Color line(Theme t) {
        return t == Theme.VANILLA ? Color.fromARGB(255, 85, 85, 85) : Color.fromARGB(30, 255, 255, 255);
    }

    private static Color barBack(Theme t) {
        return t == Theme.VANILLA ? Color.fromARGB(255, 85, 85, 85) : Color.fromARGB(35, 255, 255, 255);
    }

    private static Color rgb(int rgb) {
        return Color.fromARGB(255, (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
    }
}
