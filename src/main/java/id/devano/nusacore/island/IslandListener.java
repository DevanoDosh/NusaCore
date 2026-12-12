package id.devano.nusacore.island;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/** Proteksi pulau: pemain hanya bisa membangun di pulaunya sendiri. */
public class IslandListener implements Listener {
    private final NusaCore plugin;

    public IslandListener(NusaCore plugin) { this.plugin = plugin; }

    private boolean denied(Player p, Location l) {
        if (!plugin.islands().isIslandWorld(l.getWorld()) || p.isOp()) return false;
        boolean acid = plugin.islands().isAcidWorld(l.getWorld());
        int own = plugin.islands().indexOf(p.getUniqueId(), acid);
        return own < 0 || plugin.islands().indexAt(l) != own;
    }

    private void check(Player p, Location l, Cancellable e) {
        if (denied(p, l)) {
            e.setCancelled(true);
            p.sendActionBar(Msg.color("&cIni bukan pulaumu."));
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBreak(BlockBreakEvent e) { check(e.getPlayer(), e.getBlock().getLocation(), e); }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlace(BlockPlaceEvent e) { check(e.getPlayer(), e.getBlock().getLocation(), e); }

    @EventHandler(priority = EventPriority.LOW)
    public void onBucket(PlayerBucketEmptyEvent e) { check(e.getPlayer(), e.getBlock().getLocation(), e); }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getClickedBlock() != null) check(e.getPlayer(), e.getClickedBlock().getLocation(), e);
    }

    /** Sebelum keluar dari world pulau: simpan inventory pulau. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getTo() == null) return;
        World from = e.getFrom().getWorld();
        World to = e.getTo().getWorld();
        if (from.equals(to) || !plugin.islands().isIslandWorld(from)) return;
        plugin.islands().saveInventory(e.getPlayer(), plugin.islands().isAcidWorld(from));
    }

    /** Masuk world pulau: pulihkan inventory pulau. */
    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent e) {
        World now = e.getPlayer().getWorld();
        if (plugin.islands().isIslandWorld(now)) {
            plugin.islands().restoreInventory(e.getPlayer(), plugin.islands().isAcidWorld(now));
        }
    }

    /** Keluar server di pulau: simpan juga. */
    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        World w = e.getPlayer().getWorld();
        if (plugin.islands().isIslandWorld(w)) plugin.islands().saveInventory(e.getPlayer(), plugin.islands().isAcidWorld(w));
    }

    /** Jatuh ke void = kembali ke home, bukan mati. */
    @EventHandler
    public void onVoid(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.VOID || !plugin.islands().isIslandWorld(p.getWorld())) return;
        e.setCancelled(true);
        p.setFallDistance(0);
        plugin.islands().goHome(p, plugin.islands().isAcidWorld(p.getWorld()));
    }

    /** Mati di world pulau = respawn di pulau sendiri. */
    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        if (!plugin.islands().isIslandWorld(p.getWorld())) return;
        boolean acid = plugin.islands().isAcidWorld(p.getWorld());
        if (plugin.islands().has(p.getUniqueId(), acid)) {
            int idx = plugin.islands().indexOf(p.getUniqueId(), acid);
            e.setRespawnLocation(plugin.islands().center(idx, acid).add(0, 2, 0));
        }
    }
}
