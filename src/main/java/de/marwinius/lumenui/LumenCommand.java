package de.marwinius.lumenui;

import de.marwinius.lumenui.holo.HoloSession.Screen;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /lumenui                 open the main menu
 * /lumenui open <screen>   open home, shop, quests, leaderboard or settings
 * /lumenui chest [screen]  open the chest version (what Bedrock players see)
 * /lumenui close
 * /lumenui reload
 */
final class LumenCommand implements TabExecutor {

    private static final TextColor GRAY = TextColor.color(0xB9B4A8);
    private static final TextColor RED = TextColor.color(0xFF8A7A);

    private final LumenUI plugin;

    LumenCommand(LumenUI plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "open" : args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("reload")) {
            if (!sender.hasPermission("lumenui.admin")) {
                sender.sendMessage(Component.text("No permission.", RED));
                return true;
            }
            plugin.holo().closeAll();
            plugin.load();
            sender.sendMessage(Component.text("LumenUI reloaded.", GRAY));
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage(Component.text("Only players can open menus.", RED));
            return true;
        }
        if (!p.hasPermission("lumenui.use")) {
            p.sendMessage(Component.text("No permission.", RED));
            return true;
        }

        switch (sub) {
            case "close" -> plugin.holo().close(p);
            case "chest" -> {
                Screen screen = parse(args.length > 1 ? args[1] : "home");
                if (screen == null) return usage(p);
                plugin.holo().close(p);
                plugin.chest().open(p, screen);
            }
            case "open" -> {
                Screen screen = parse(args.length > 1 ? args[1] : "home");
                if (screen == null) return usage(p);
                plugin.open(p, screen);
            }
            default -> {
                // "/lumenui shop" works as a shortcut too
                Screen screen = parse(sub);
                if (screen == null) return usage(p);
                plugin.open(p, screen);
            }
        }
        return true;
    }

    private boolean usage(CommandSender s) {
        s.sendMessage(Component.text("/lumenui [open|chest] [home|shop|quests|leaderboard|settings], /lumenui close, /lumenui reload", GRAY));
        return true;
    }

    private static Screen parse(String s) {
        try {
            return Screen.valueOf(s.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("open", "chest", "close", "home", "shop", "quests", "leaderboard", "settings"));
            if (sender.hasPermission("lumenui.admin")) options.add("reload");
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("open") || args[0].equalsIgnoreCase("chest"))) {
            for (Screen s : Screen.values()) options.add(s.name().toLowerCase(Locale.ROOT));
        }
        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(o -> !o.startsWith(last));
        return options;
    }
}
