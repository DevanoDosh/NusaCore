package id.devano.nusacore.game;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Mengatur arena (arenas.yml) dan game yang sedang berjalan. */
public class GameManager {
    private final NusaCore plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private final Map<String, Game> games = new HashMap<>();   // nama arena -> game aktif
    private final Map<UUID, Game> byPlayer = new HashMap<>();

    public GameManager(NusaCore plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = data.getConfigurationSection("arenas");
        if (sec != null) {
            for (String name : sec.getKeys(false)) {
                try {
                    arenas.put(name.toLowerCase(), Arena.load(name, sec.getConfigurationSection(name)));
                } catch (Exception e) {
                    plugin.getLogger().warning("Arena " + name + " gagal dimuat: " + e.getMessage());
                }
            }
        }
    }

    // ---------------- Arena ----------------

    public Arena arena(String name) { return arenas.get(name.toLowerCase()); }

    public Collection<Arena> arenas() { return arenas.values(); }

    public Arena createArena(String name, GameType type, String template) {
        Arena a = new Arena(name, type, template);
        arenas.put(name.toLowerCase(), a);
        saveArena(a);
        return a;
    }

    public void saveArena(Arena a) {
        a.save(data.createSection("arenas." + a.name));
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Gagal simpan arenas.yml: " + e.getMessage());
        }
    }

    // ---------------- Pemain ----------------

    public boolean isInGame(Player p) { return byPlayer.containsKey(p.getUniqueId()); }

    public Game gameOf(Player p) { return byPlayer.get(p.getUniqueId()); }

    public Game gameByWorld(World w) {
        for (Game g : games.values()) if (g.world.equals(w)) return g;
        return null;
    }

    public int playerCount(GameType type) {
        int n = 0;
        for (Game g : games.values()) if (g.arena.type == type) n += g.size();
        return n;
    }

    public void untrack(Player p) { byPlayer.remove(p.getUniqueId()); }

    /** Gabung ke arena yang paling ramai tapi masih muat (supaya cepat mulai). */
    public void joinAny(Player p, GameType type) {
        if (isInGame(p)) {
            Msg.send(p, "&cKamu sudah ada di dalam game. Ketik /" + (type == GameType.SKYWARS ? "sw" : "bw") + " leave");
            return;
        }
        Game best = null;
        for (Game g : games.values()) {
            if (g.arena.type == type && g.canJoin() && (best == null || g.size() > best.size())) best = g;
        }
        if (best != null) {
            track(p, best);
            return;
        }
        for (Arena a : arenas.values()) {
            if (a.type == type && a.isReady() && !games.containsKey(a.name.toLowerCase())) {
                join(p, a);
                return;
            }
        }
        Msg.send(p, "&cSemua arena " + type.display + " sedang penuh/berjalan, atau belum ada arena yang siap.");
    }

    public void join(Player p, Arena a) {
        if (isInGame(p)) {
            Msg.send(p, "&cKamu sudah ada di dalam game.");
            return;
        }
        if (!a.isReady()) {
            Msg.send(p, "&cArena &f" + a.name + " &cbelum selesai di-setup.");
            return;
        }
        Game g = games.get(a.name.toLowerCase());
        if (g == null) {
            try {
                g = a.type == GameType.SKYWARS ? new SkyWarsGame(plugin, this, a) : new BedWarsGame(plugin, this, a);
            } catch (IOException e) {
                Msg.send(p, "&cGagal membuka arena: " + e.getMessage());
                plugin.getLogger().warning("Arena " + a.name + ": " + e.getMessage());
                return;
            }
            games.put(a.name.toLowerCase(), g);
        }
        if (!g.canJoin()) {
            Msg.send(p, "&cArena sedang berjalan atau penuh.");
            return;
        }
        track(p, g);
    }

    private void track(Player p, Game g) {
        if (g.join(p)) byPlayer.put(p.getUniqueId(), g);
        else Msg.send(p, "&cTidak bisa bergabung ke arena itu.");
    }

    public void leave(Player p, boolean toLobby) {
        Game g = byPlayer.remove(p.getUniqueId());
        if (g != null) g.leave(p, toLobby);
        else if (toLobby) plugin.lobby().send(p);
    }

    void remove(Game g) {
        games.values().remove(g);
        byPlayer.values().removeIf(x -> x == g);
    }

    public void shutdown() {
        for (Game g : new ArrayList<>(games.values())) g.stop();
    }
}
