package de.marwinius.lumenui;

import de.marwinius.lumenui.chest.ChestMenuAccess;
import de.marwinius.lumenui.holo.HoloSession;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Input for open floating menus, plus clicks in chest menus. */
public final class MenuListener implements Listener {

    private final LumenUI plugin;

    public MenuListener(LumenUI plugin) {
        this.plugin = plugin;
    }

    private HoloSession session(Player p) {
        return plugin.holo().get(p);
    }

    // ---- clicking: a swing is a left-click; right-clicks also count

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSwing(PlayerAnimationEvent e) {
        if (e.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        HoloSession s = session(e.getPlayer());
        if (s != null) s.click();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent e) {
        HoloSession s = session(e.getPlayer());
        if (s == null) return;
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND
                && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            s.click();
        }
    }

    // ---- while a menu is open, the player can't break, build or hit things by accident

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (session(e.getPlayer()) != null) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (session(e.getPlayer()) != null) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p && session(p) != null) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        HoloSession s = session(e.getPlayer());
        if (s == null) return;
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND) s.click();
    }

    // ---- like Wrapped: while a menu is open the player stands still and can only look around

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (session(e.getPlayer()) == null) return;
        Location from = e.getFrom();
        Location to = e.getTo();
        if (from.getX() != to.getX() || from.getZ() != to.getZ()) {
            Location fixed = from.clone();
            fixed.setY(to.getY()); // still allow falling, so nobody hangs in the air
            fixed.setYaw(to.getYaw());
            fixed.setPitch(to.getPitch());
            e.setTo(fixed);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (session(e.getPlayer()) != null) e.setCancelled(true);
    }

    /** Getting hurt closes the menu, so nobody is stuck in it during a fight. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && session(p) != null) plugin.holo().close(p);
    }

    // ---- closing

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent e) {
        if (e.isSneaking()) plugin.holo().close(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.holo().close(e.getPlayer());
        plugin.packs().setLoaded(e.getPlayer().getUniqueId(), false);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        plugin.holo().close(e.getEntity());
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent e) {
        plugin.holo().close(e.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getTo() == null) return;
        if (!e.getFrom().getWorld().equals(e.getTo().getWorld()) || e.getFrom().distanceSquared(e.getTo()) > 4) {
            plugin.holo().close(e.getPlayer());
        }
    }

    // ---- resource pack

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) plugin.packs().send(p);
        }, 20L);
    }

    @EventHandler
    public void onPackStatus(PlayerResourcePackStatusEvent e) {
        if (!PackManager.PACK_ID.equals(e.getID()) && !PackManager.MERGED_PACK_ID.equals(e.getID())) return;
        switch (e.getStatus()) {
            case SUCCESSFULLY_LOADED -> plugin.packs().setLoaded(e.getPlayer().getUniqueId(), true);
            case DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED ->
                    plugin.packs().setLoaded(e.getPlayer().getUniqueId(), false);
            default -> {
            }
        }
    }

    // ---- chest menus

    @EventHandler(ignoreCancelled = true)
    public void onChestClick(InventoryClickEvent e) {
        if (!ChestMenuAccess.isMenu(e.getView().getTopInventory())) return;
        e.setCancelled(true);
        if (e.getRawSlot() >= 0 && e.getRawSlot() < e.getView().getTopInventory().getSize()) {
            ChestMenuAccess.click(e.getView().getTopInventory(), e.getRawSlot());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onChestDrag(InventoryDragEvent e) {
        if (ChestMenuAccess.isMenu(e.getView().getTopInventory())) e.setCancelled(true);
    }
}
