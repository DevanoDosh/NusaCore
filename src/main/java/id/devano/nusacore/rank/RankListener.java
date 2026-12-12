package id.devano.nusacore.rank;

import id.devano.nusacore.NusaCore;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;

@SuppressWarnings("deprecation") // AsyncPlayerChatEvent masih didukung Paper dan paling sederhana
public class RankListener implements Listener {
    private final NusaCore plugin;

    public RankListener(NusaCore plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        String prefix = plugin.ranks().prefix(e.getPlayer());
        e.setFormat(prefix + "%1$s§7: §f%2$s");
    }

    /** Matikan fly otomatis saat pindah ke world yang tidak mengizinkan fly. */
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        if (p.isOp() || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return;
        if (!plugin.ranks().flyAllowedIn(p)) {
            p.setFlying(false);
            p.setAllowFlight(false);
        }
    }
}
