package de.marwinius.lumenui.chest;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A plain chest GUI. Used for Bedrock players, where it shows up as a native Bedrock inventory. */
public final class ChestMenu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Runnable> actions = new HashMap<>();

    public ChestMenu(int rows, String title) {
        this.inventory = Bukkit.createInventory(this, rows * 9, Component.text(title));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void set(int slot, ItemStack item, Runnable action) {
        inventory.setItem(slot, item);
        if (action != null) actions.put(slot, action);
    }

    void click(int slot) {
        Runnable r = actions.get(slot);
        if (r != null) r.run();
    }

    public static ItemStack item(Material m, String name, int nameColor, String... lore) {
        return item(new ItemStack(m), Component.text(name, TextColor.color(nameColor)), lore);
    }

    public static ItemStack item(ItemStack stack, Component name, String... lore) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(name.decoration(TextDecoration.ITALIC, false));
            List<Component> lines = new ArrayList<>();
            for (String l : lore) {
                lines.add(Component.text(l, TextColor.color(0xAAAAAA)).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lines);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
