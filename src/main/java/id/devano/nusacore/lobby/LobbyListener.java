package id.devano.nusacore.lobby;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.game.GameType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public class LobbyListener implements Listener {
    private final NusaCore plugin;

    public LobbyListener(NusaCore plugin) { this.plugin = plugin; }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.lobby().send(e.getPlayer());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getItem() == null || e.getItem().getType() != Material.COMPASS) return;
        if (!plugin.lobby().isLobby(e.getPlayer().getWorld())) return;
        if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            e.setCancelled(true);
            plugin.lobby().openSelector(e.getPlayer());
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getInventory().getHolder() instanceof LobbyManager.SelectorHolder) {
            e.setCancelled(true);
            p.closeInventory();
            switch (e.getRawSlot()) {
                case LobbyManager.SLOT_SKYBLOCK -> plugin.islands().goHome(p, false);
                case LobbyManager.SLOT_ACID -> plugin.islands().goHome(p, true);
                case LobbyManager.SLOT_SKYWARS -> plugin.games().joinAny(p, GameType.SKYWARS);
                case LobbyManager.SLOT_BEDWARS -> plugin.games().joinAny(p, GameType.BEDWARS);
                default -> { }
            }
            return;
        }
        // Kunci inventory pemain biasa di lobby
        if (plugin.lobby().isLobby(p.getWorld()) && !p.isOp()) e.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (plugin.lobby().isLobby(e.getPlayer().getWorld()) && !e.getPlayer().isOp()) e.setCancelled(true);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (plugin.lobby().isLobby(e.getPlayer().getWorld()) && !e.getPlayer().isOp()) e.setCancelled(true);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (plugin.lobby().isLobby(e.getPlayer().getWorld()) && !e.getPlayer().isOp()) e.setCancelled(true);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!plugin.lobby().isLobby(p.getWorld())) return;
        e.setCancelled(true);
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID) p.teleport(plugin.lobby().spawn());
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent e) {
        if (plugin.lobby().isLobby(e.getEntity().getWorld())) e.setCancelled(true);
    }
}
