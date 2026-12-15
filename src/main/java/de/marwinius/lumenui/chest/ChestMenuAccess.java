package de.marwinius.lumenui.chest;

import org.bukkit.inventory.Inventory;

/** Lets the listener reach chest menus without exposing their click handling. */
public final class ChestMenuAccess {

    private ChestMenuAccess() {
    }

    public static boolean isMenu(Inventory inv) {
        return inv.getHolder() instanceof ChestMenu;
    }

    public static void click(Inventory inv, int slot) {
        if (inv.getHolder() instanceof ChestMenu menu) menu.click(slot);
    }
}
