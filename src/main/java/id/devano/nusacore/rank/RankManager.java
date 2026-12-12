package id.devano.nusacore.rank;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Menyimpan rank per pemain di ranks.yml dan menjalankan efek partikel LEGEND. */
public class RankManager {
    private final NusaCore plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Map<UUID, Rank> cache = new HashMap<>();

    public RankManager(NusaCore plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "ranks.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        for (String key : data.getKeys(false)) {
            Rank r = Rank.parse(data.getString(key, "MEMBER"));
            if (r != null) cache.put(UUID.fromString(key), r);
        }
        startParticleTask();
    }

    public Rank get(UUID id) { return cache.getOrDefault(id, Rank.MEMBER); }

    public void set(UUID id, Rank rank) {
        cache.put(id, rank);
        data.set(id.toString(), rank.name());
        save();
        Player p = Bukkit.getPlayer(id);
        if (p != null && !rank.fly && p.getAllowFlight() && !p.isOp()) {
            p.setAllowFlight(false);
            p.setFlying(false);
        }
    }

    public String prefix(Player p) {
        String key = "ranks." + get(p.getUniqueId()).name().toLowerCase() + ".prefix";
        return Msg.color(plugin.getConfig().getString(key, "&7"));
    }

    public boolean flyAllowedIn(Player p) {
        return plugin.getConfig().getStringList("fly-worlds").contains(p.getWorld().getName());
    }

    public void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Gagal simpan ranks.yml: " + e.getMessage());
        }
    }

    private void startParticleTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!get(p.getUniqueId()).particle) continue;
                if (plugin.games().isInGame(p)) continue; // tidak dipakai di minigame
                p.getWorld().spawnParticle(Particle.FLAME, p.getLocation().add(0, 0.1, 0), 3, 0.25, 0.05, 0.25, 0.01);
                p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 2.2, 0), 1, 0.2, 0.1, 0.2, 0.0);
            }
        }, 20L, 5L);
    }
}
