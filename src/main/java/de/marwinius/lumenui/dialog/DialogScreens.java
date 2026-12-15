package de.marwinius.lumenui.dialog;

import de.marwinius.lumenui.LumenUI;
import de.marwinius.lumenui.data.Leaderboard;
import de.marwinius.lumenui.data.Quests;
import de.marwinius.lumenui.data.Shop;
import de.marwinius.lumenui.holo.HoloSession.Screen;
import de.marwinius.lumenui.holo.Theme;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The menus as vanilla Dialog screens (Minecraft 1.21.6+): a real GUI with the mouse,
 * the world blurred behind it. This is the plain look ("A") that every player gets;
 * the resource-pack look ("B") will be built on top of the same screens.
 */
public final class DialogScreens {

    private static final TextColor WHITE = TextColor.color(0xFFFFFF);
    private static final TextColor GRAY = TextColor.color(0xAAAAAA);
    private static final TextColor GOLD = TextColor.color(0xF2B84B);
    private static final TextColor GREEN = TextColor.color(0x7EE08A);
    private static final TextColor RED = TextColor.color(0xFF8A7A);

    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder()
            .uses(1).lifetime(Duration.ofMinutes(30)).build();

    private final LumenUI plugin;

    public DialogScreens(LumenUI plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, Screen screen) {
        switch (screen) {
            case HOME -> home(p);
            case QUESTS -> quests(p);
            case LEADERBOARD -> leaderboard(p);
            case SETTINGS -> settings(p);
            case SHOP -> shop(p);
        }
    }

    // ---------------------------------------------------------------- screens

    private void home(Player p) {
        int ready = plugin.quests().readyCount(p);
        int rank = plugin.leaderboard().rankOf(p.getUniqueId());
        List<DialogBody> body = List.of(DialogBody.plainMessage(
                text("Welcome back, ", GRAY).append(text(p.getName(), WHITE))
                        .append(text("  ·  Balance ", GRAY)).append(text(balance(p), GOLD))));

        List<ActionButton> buttons = List.of(
                button(text("Shop", WHITE), "Buy blocks, tools and more", 150, this::shop),
                button(ready > 0 ? text("Quests (" + ready + ")", GREEN) : text("Quests", WHITE),
                        ready > 0 ? ready + " rewards ready" : "No rewards ready yet", 150, this::quests),
                button(text("Leaderboard", WHITE), rank > 0 ? "You are #" + rank : "Not ranked yet", 150, this::leaderboard),
                button(text("Settings", WHITE), "Panel style", 150, this::settings));

        show(p, "Lumen", body, buttons, 2, button(text("Close", WHITE), null, 200, Player::closeDialog));
    }

    private void quests(Player p) {
        List<DialogBody> body = new ArrayList<>();
        List<ActionButton> buttons = new ArrayList<>();
        List<Quests.Quest> all = plugin.quests().all();
        if (all.isEmpty()) body.add(DialogBody.plainMessage(text("No quests set up yet.", GRAY)));

        for (Quests.Quest q : all) {
            long progress = plugin.quests().progress(p, q);
            boolean done = progress >= q.goal();
            boolean claimed = plugin.quests().claimed(p, q);
            Material icon = claimed ? Material.BOOK : done ? Material.ENCHANTED_BOOK : Material.WRITABLE_BOOK;
            Component status = claimed ? text("Claimed", GRAY) : done ? text("Ready to claim", GREEN) : text(q.countText(progress), GRAY);
            Component desc = text(q.name(), WHITE).decoration(TextDecoration.BOLD, true)
                    .append(Component.newline())
                    .append(text(bar(progress, q.goal()) + " ", done ? GREEN : GOLD)).append(status)
                    .append(Component.newline())
                    .append(text("Reward: " + q.rewardText(), GRAY));
            body.add(itemRow(new ItemStack(icon), desc));

            if (done && !claimed) {
                buttons.add(button(text("Claim: " + q.name(), GREEN), q.rewardText(), 200, pl -> {
                    if (plugin.quests().claim(pl, q, plugin.wallet())) {
                        pl.sendMessage(text("Quest complete: " + q.name() + " (" + q.rewardText() + ")", GREEN));
                        pl.playSound(pl.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                    }
                    quests(pl);
                }));
            }
        }
        show(p, "Quests", body, buttons, 1, back(this::home));
    }

    private void leaderboard(Player p) {
        List<DialogBody> body = new ArrayList<>();
        List<Leaderboard.Entry> list = plugin.leaderboard().entries();
        String label = plugin.settings().leaderboardLabel;
        if (list.isEmpty()) {
            body.add(DialogBody.plainMessage(text("Nobody ranked yet.", GRAY)));
        } else {
            TextColor[] podium = {GOLD, TextColor.color(0xC9D1D9), TextColor.color(0xD39A6A)};
            for (int i = 0; i < Math.min(3, list.size()); i++) {
                Leaderboard.Entry e = list.get(i);
                body.add(itemRow(head(e), text("#" + (i + 1) + "  ", podium[i]).decoration(TextDecoration.BOLD, true)
                        .append(text(e.name(), WHITE)).append(Component.newline())
                        .append(text(e.value() + " " + label, GRAY))));
            }
            Component rest = Component.empty();
            for (int i = 3; i < Math.min(10, list.size()); i++) {
                Leaderboard.Entry e = list.get(i);
                boolean me = e.uuid().equals(p.getUniqueId());
                if (i > 3) rest = rest.append(Component.newline());
                rest = rest.append(text("#" + (i + 1) + "  ", GRAY)).append(text(e.name(), me ? GOLD : WHITE))
                        .append(text("  ·  " + e.value() + " " + label, GRAY));
            }
            if (list.size() > 3) body.add(DialogBody.plainMessage(rest, 250));
            int rank = plugin.leaderboard().rankOf(p.getUniqueId());
            if (rank > 0) body.add(DialogBody.plainMessage(text("Your rank: #" + rank, GOLD)));
        }
        show(p, "Leaderboard", body, List.of(), 1, back(this::home));
    }

    private void settings(Player p) {
        Theme current = plugin.data().theme(p, plugin.settings().defaultTheme);
        List<DialogBody> body = List.of(DialogBody.plainMessage(
                text("Panel style", WHITE).decoration(TextDecoration.BOLD, true).append(Component.newline())
                        .append(text("Changes the colours of your menus. Saved for you.", GRAY))));
        List<ActionButton> buttons = new ArrayList<>();
        for (Theme t : Theme.values()) {
            boolean active = t == current;
            buttons.add(button(active ? text("✔ " + t.displayName, GREEN) : text(t.displayName, WHITE),
                    active ? "Selected" : "Use " + t.displayName, 100, pl -> {
                        plugin.data().setTheme(pl, t);
                        settings(pl);
                    }));
        }
        show(p, "Settings", body, buttons, 3, back(this::home));
    }

    private void shop(Player p) {
        List<Shop.Category> cats = plugin.shop().categories();
        List<DialogBody> body = List.of(DialogBody.plainMessage(text("Balance: ", GRAY).append(text(balance(p), GOLD))));
        List<ActionButton> buttons = new ArrayList<>();
        for (Shop.Category cat : cats) {
            buttons.add(button(text(cat.name(), WHITE), cat.items().size() + " items", 150, pl -> category(pl, cat)));
        }
        if (cats.isEmpty()) body = List.of(DialogBody.plainMessage(text("The shop is empty. Add items in shop.yml.", GRAY)));
        show(p, "Shop", body, buttons, 2, back(this::home));
    }

    private void category(Player p, Shop.Category cat) {
        String cur = plugin.settings().currency;
        List<DialogBody> body = List.of(DialogBody.plainMessage(text("Balance: ", GRAY).append(text(balance(p), GOLD))));
        List<ActionButton> buttons = new ArrayList<>();
        for (Shop.Item item : cat.items()) {
            Component label = item.name().colorIfAbsent(WHITE).append(text(" x" + item.amount(), GRAY))
                    .append(text("  " + Shop.money(item.price()) + " " + cur, GOLD));
            buttons.add(button(label, "Click to buy", 200, pl -> confirm(pl, cat, item)));
        }
        show(p, "Shop · " + cat.name(), body, buttons, 2, back(this::shop));
    }

    private void confirm(Player p, Shop.Category cat, Shop.Item item) {
        String cur = plugin.settings().currency;
        double bal = plugin.wallet().balance(p);
        boolean affordable = bal >= item.price();
        Component desc = item.name().colorIfAbsent(WHITE).decoration(TextDecoration.BOLD, true)
                .append(text(" x" + item.amount(), GRAY)).append(Component.newline())
                .append(text("Price: ", GRAY)).append(text(Shop.money(item.price()) + " " + cur, GOLD)).append(Component.newline())
                .append(affordable
                        ? text("Balance after: " + Shop.money(bal - item.price()) + " " + cur, GRAY)
                        : text("You don't have enough money.", RED));
        List<DialogBody> body = List.of(itemRow(item.icon(), desc));

        ActionButton cancel = button(text("Cancel", WHITE), null, 150, pl -> category(pl, cat));
        if (!affordable) {
            show(p, "Confirm purchase", body, List.of(), 1, cancel);
            return;
        }
        ActionButton buy = button(text("Buy", GREEN), null, 150, pl -> {
            if (plugin.shop().buy(pl, item, plugin.wallet()) == Shop.Result.OK) {
                pl.sendMessage(text("Bought ", GREEN).append(item.name())
                        .append(text(" x" + item.amount() + " for " + Shop.money(item.price()) + " " + cur, GREEN)));
                pl.playSound(pl.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
            } else {
                pl.sendMessage(text("You can't afford that.", RED));
            }
            category(pl, cat);
        });
        Dialog d = Dialog.create(b -> b.empty()
                .base(base("Confirm purchase", body))
                .type(DialogType.confirmation(buy, cancel)));
        p.showDialog(d);
    }

    // ---------------------------------------------------------------- building blocks

    private void show(Player p, String title, List<DialogBody> body, List<ActionButton> buttons, int columns, ActionButton exit) {
        DialogType type = buttons.isEmpty()
                ? DialogType.notice(exit)
                : DialogType.multiAction(buttons, exit, columns);
        Dialog d = Dialog.create(b -> b.empty().base(base(title, body)).type(type));
        p.showDialog(d);
    }

    private DialogBase base(String title, List<DialogBody> body) {
        return DialogBase.builder(text(title, WHITE))
                .canCloseWithEscape(true)
                .pause(false)
                // Keep the current screen up after a click: every button opens the next screen itself,
                // so it is swapped in directly, with no "waiting for server" screen in between.
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(body)
                .build();
    }

    private ActionButton back(Consumer<Player> target) {
        return button(text("Back", WHITE), null, 150, target);
    }

    private ActionButton button(Component label, String tooltip, int width, Consumer<Player> onClick) {
        DialogAction action = DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player pl)) return;
            Runnable run = () -> {
                pl.playSound(pl.getLocation(), plugin.settings().clickSound, 0.6f, 1.2f);
                onClick.accept(pl);
            };
            if (Bukkit.isPrimaryThread()) run.run();
            else Bukkit.getScheduler().runTask(plugin, run);
        }, ONCE);
        return ActionButton.create(label, tooltip == null ? null : text(tooltip, GRAY), width, action);
    }

    private static DialogBody itemRow(ItemStack icon, Component description) {
        return DialogBody.item(icon)
                .description(DialogBody.plainMessage(description, 220))
                .showTooltip(false)
                .build();
    }

    private static ItemStack head(Leaderboard.Entry e) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(Bukkit.getOfflinePlayer(e.uuid()));
            head.setItemMeta(meta);
        }
        return head;
    }

    private String balance(Player p) {
        return Shop.money(plugin.wallet().balance(p)) + " " + plugin.settings().currency;
    }

    private static String bar(long progress, long goal) {
        int filled = (int) Math.round(Math.min(1.0, progress / (double) goal) * 12);
        return "■".repeat(filled) + "□".repeat(12 - filled);
    }

    private static Component text(String s, TextColor c) {
        return Component.text(s, c);
    }
}
