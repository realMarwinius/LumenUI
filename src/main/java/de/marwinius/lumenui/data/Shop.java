package de.marwinius.lumenui.data;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** Categories and items from shop.yml, plus the buy logic shared by both menu kinds. */
public final class Shop {

    public record Item(String id, Material material, int amount, double price, Component name,
                       boolean giveItem, List<String> commands) {
        public ItemStack icon() {
            return new ItemStack(material, Math.max(1, Math.min(amount, material.getMaxStackSize())));
        }
    }

    public record Category(String id, String name, List<Item> items) {
    }

    public enum Result { OK, NOT_ENOUGH_MONEY }

    private final List<Category> categories = new ArrayList<>();

    public Shop(File file, Logger log) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection cats = yml.getConfigurationSection("categories");
        if (cats == null) return;
        for (String catId : cats.getKeys(false)) {
            ConfigurationSection cs = cats.getConfigurationSection(catId);
            if (cs == null) continue;
            List<Item> items = new ArrayList<>();
            ConfigurationSection is = cs.getConfigurationSection("items");
            if (is != null) {
                for (String itemId : is.getKeys(false)) {
                    ConfigurationSection s = is.getConfigurationSection(itemId);
                    if (s == null) continue;
                    Material mat = Material.matchMaterial(s.getString("material", "STONE"));
                    if (mat == null || !mat.isItem()) {
                        log.warning("shop.yml: unknown material for " + catId + "." + itemId);
                        continue;
                    }
                    String rawName = s.getString("name");
                    Component name = rawName != null
                            ? MiniMessage.miniMessage().deserialize(rawName)
                            : Component.text(pretty(mat));
                    items.add(new Item(itemId, mat, Math.max(1, s.getInt("amount", 1)), s.getDouble("price", 0),
                            name, s.getBoolean("give-item", true), s.getStringList("commands")));
                }
            }
            categories.add(new Category(catId, cs.getString("name", catId), items));
        }
    }

    public List<Category> categories() {
        return categories;
    }

    public Result buy(Player p, Item item, Wallet wallet) {
        if (!wallet.withdraw(p, item.price())) return Result.NOT_ENOUGH_MONEY;
        if (item.giveItem()) {
            int left = item.amount();
            while (left > 0) {
                int n = Math.min(left, item.material().getMaxStackSize());
                Map<Integer, ItemStack> overflow = p.getInventory().addItem(new ItemStack(item.material(), n));
                overflow.values().forEach(rest -> p.getWorld().dropItemNaturally(p.getLocation(), rest));
                left -= n;
            }
        }
        for (String cmd : item.commands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", p.getName()));
        }
        return Result.OK;
    }

    public static String pretty(Material m) {
        String[] parts = m.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder b = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (b.length() > 0) b.append(' ');
            b.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return b.toString();
    }

    public static String money(double v) {
        if (v == Math.floor(v)) return String.format(Locale.US, "%,d", (long) v);
        return String.format(Locale.US, "%,.2f", v);
    }
}
