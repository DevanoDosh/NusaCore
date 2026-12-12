package id.devano.nusacore.game;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class GameListener implements Listener {
    private final NusaCore plugin;

    public GameListener(NusaCore plugin) { this.plugin = plugin; }

    private Game game(Player p) { return plugin.games().gameOf(p); }

    private boolean playing(Game g) { return g != null && g.state() == GameState.PLAYING; }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        if (plugin.games().isInGame(e.getPlayer())) plugin.games().leave(e.getPlayer(), false);
    }

    /** Item "Keluar" (barrier) saat menunggu. */
    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Game g = game(e.getPlayer());
        if (g == null || e.getItem() == null || e.getItem().getType() != Material.BARRIER) return;
        if (g.state() == GameState.WAITING || g.state() == GameState.COUNTDOWN) {
            if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) {
                e.setCancelled(true);
                plugin.games().leave(e.getPlayer(), true);
            }
        }
    }

    // ---------------- Damage & kematian ----------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Game g = game(p);
        if (g == null) return;

        if (!playing(g) || !g.isAlive(p)) {
            e.setCancelled(true);
            if (e.getCause() == EntityDamageEvent.DamageCause.VOID) p.teleport(g.safeLocation(p));
            return;
        }

        Player attacker = null;
        if (e instanceof EntityDamageByEntityEvent by) {
            if (by.getDamager() instanceof Player d) attacker = d;
            else if (by.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player s) attacker = s;
            if (attacker != null) {
                if (!g.has(attacker) || !g.isAlive(attacker)) {
                    e.setCancelled(true);
                    return;
                }
                if (g instanceof BedWarsGame bw && bw.sameTeam(p, attacker)) { // tidak boleh pukul teman setim
                    e.setCancelled(true);
                    return;
                }
                if (!attacker.equals(p)) g.recordHit(p, attacker);
            }
        }

        boolean fatal = e.getCause() == EntityDamageEvent.DamageCause.VOID || e.getFinalDamage() >= p.getHealth();
        if (fatal) {
            e.setCancelled(true);
            g.handleDeath(p, attacker);
        }
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p) {
            Game g = game(p);
            if (g != null && !playing(g)) e.setCancelled(true);
        }
    }

    // ---------------- Blok ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Game g = game(e.getPlayer());
        if (g == null) return;
        if (!playing(g)) {
            e.setCancelled(true);
            return;
        }
        if (g instanceof BedWarsGame bw) {
            if (!bw.onBreak(e.getPlayer(), e.getBlock())) e.setCancelled(true);
            else if (org.bukkit.Tag.BEDS.isTagged(e.getBlock().getType())) e.setDropItems(false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Game g = game(e.getPlayer());
        if (g == null) return;
        if (!playing(g)) {
            e.setCancelled(true);
            return;
        }
        if (g instanceof BedWarsGame bw) bw.onPlace(e.getBlock());
    }

    /** TNT di BedWars hanya menghancurkan blok pasangan pemain (bukan map). */
    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        Game g = plugin.games().gameByWorld(e.getLocation().getWorld());
        if (g instanceof BedWarsGame bw) {
            e.blockList().removeIf(b -> org.bukkit.Tag.BEDS.isTagged(b.getType()) || !bw.wasPlaced(b));
            e.blockList().forEach(bw::forgetPlaced);
        }
    }

    // ---------------- Item & GUI ----------------

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        Game g = game(e.getPlayer());
        if (g != null && !playing(g)) e.setCancelled(true);
    }

    @EventHandler
    public void onVillager(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Villager)) return;
        Game g = game(e.getPlayer());
        if (g instanceof BedWarsGame bw && playing(g)) {
            e.setCancelled(true);
            ShopGui.open(e.getPlayer(), bw);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getInventory().getHolder() instanceof ShopGui.Holder holder) {
            e.setCancelled(true);
            if (e.getClickedInventory() == e.getView().getTopInventory()) ShopGui.click(p, holder.game, e.getRawSlot());
            return;
        }
        Game g = game(p);
        if (g != null && !playing(g)) {
            e.setCancelled(true);
            if (e.getCurrentItem() != null && e.getCurrentItem().getType() == Material.BARRIER) {
                Msg.send(p, "&7Klik kanan item ini di tangan untuk keluar.");
            }
        }
    }
}
