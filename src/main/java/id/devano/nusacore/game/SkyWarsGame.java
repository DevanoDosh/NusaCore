package id.devano.nusacore.game;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.LocUtil;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** SkyWars solo: tiap pemain di kandang kaca, peti diisi acak, terakhir hidup menang. */
public class SkyWarsGame extends Game {
    private static final int TIME_LIMIT = 15 * 60; // 15 menit

    private final Map<UUID, Integer> spawnOf = new HashMap<>();
    private final Random random = new Random();

    public SkyWarsGame(NusaCore plugin, GameManager manager, Arena arena) throws IOException {
        super(plugin, manager, arena);
        for (int i = 0; i < arena.spawns.size(); i++) cage(spawn(i), Material.GLASS);
    }

    private Location spawn(int i) { return LocUtil.center(LocUtil.fromRel(arena.spawns.get(i), world)); }

    @Override
    protected int countdownSeconds() { return plugin.getConfig().getInt("skywars.countdown", 15); }

    @Override
    protected Location joinLocation(Player p) {
        Set<Integer> used = new HashSet<>(spawnOf.values());
        for (int i = 0; i < arena.spawns.size(); i++) {
            if (!used.contains(i)) {
                spawnOf.put(p.getUniqueId(), i);
                return spawn(i);
            }
        }
        return spawn(0);
    }

    @Override
    public Location safeLocation(Player p) {
        Integer i = spawnOf.get(p.getUniqueId());
        return spawn(i == null ? 0 : i);
    }

    /** Kandang kaca 3x3 di sekitar titik spawn (dalam 1x1, tinggi 3). */
    private void cage(Location c, Material m) {
        int x = c.getBlockX(), y = c.getBlockY(), z = c.getBlockZ();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dy = -1; dy <= 3; dy++) {
                    boolean shell = dy == -1 || dy == 3 || dx != 0 || dz != 0;
                    if (!shell) continue;
                    Block b = world.getBlockAt(x + dx, y + dy, z + dz);
                    if (m == Material.AIR ? b.getType() == Material.GLASS : b.getType().isAir()) b.setType(m, false);
                }
    }

    @Override
    protected void start() {
        for (int i = 0; i < arena.spawns.size(); i++) cage(spawn(i), Material.AIR);
        fillChests();
        broadcast("&aKandang terbuka! Peti sudah terisi. Bertahanlah sampai akhir!");
    }

    private void fillChests() {
        List<LootEntry> loot = LootEntry.parse(plugin.getConfig().getStringList("skywars.chest-loot"));
        if (loot.isEmpty()) return;
        // muat chunk di sekitar semua spawn supaya peti ikut terbaca
        for (String s : arena.spawns) {
            Location l = LocUtil.fromRel(s, world);
            int cx = l.getBlockX() >> 4, cz = l.getBlockZ() >> 4;
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) world.getChunkAt(cx + dx, cz + dz);
        }
        for (Chunk chunk : world.getLoadedChunks()) {
            for (BlockState state : chunk.getTileEntities()) {
                if (!(state instanceof Chest chest)) continue;
                Inventory inv = chest.getBlockInventory();
                inv.clear();
                int count = 4 + random.nextInt(4);
                for (int i = 0; i < count; i++) {
                    ItemStack it = LootEntry.roll(loot, random);
                    inv.setItem(random.nextInt(inv.getSize()), it);
                }
            }
        }
    }

    @Override
    protected void onTick() {
        int left = TIME_LIMIT - seconds;
        if (left == 60) broadcast("&eSisa waktu &c1 menit&e!");
        if (left <= 0) win("&7Tidak ada (waktu habis)", new ArrayList<>());
    }

    @Override
    protected void onDeath(Player p, Player killer) {
        if (p.getLocation().getY() < world.getMinHeight() + 5) p.teleport(safeLocation(p).add(0, 10, 0));
        eliminate(p);
    }

    @Override
    protected void onLeave(Player p) { spawnOf.remove(p.getUniqueId()); }

    @Override
    protected void checkWin() {
        if (state != GameState.PLAYING || alive.size() > 1) return;
        List<Player> winners = new ArrayList<>();
        for (Player p : online()) if (alive.contains(p.getUniqueId())) winners.add(p);
        win(winners.isEmpty() ? "&7Tidak ada" : "&a" + winners.get(0).getName(), winners);
    }

    /** Satu baris loot: MATERIAL:min-max:bobot */
    record LootEntry(Material material, int min, int max, int weight) {
        static List<LootEntry> parse(List<String> lines) {
            List<LootEntry> out = new ArrayList<>();
            for (String line : lines) {
                try {
                    String[] p = line.split(":");
                    Material m = Material.valueOf(p[0].toUpperCase());
                    String[] r = p[1].split("-");
                    out.add(new LootEntry(m, Integer.parseInt(r[0]), Integer.parseInt(r[1]), Integer.parseInt(p[2])));
                } catch (Exception ignored) {
                    // baris salah format dilewati
                }
            }
            return out;
        }

        static ItemStack roll(List<LootEntry> list, Random random) {
            int total = 0;
            for (LootEntry e : list) total += e.weight;
            int pick = random.nextInt(Math.max(1, total));
            for (LootEntry e : list) {
                pick -= e.weight;
                if (pick < 0) return new ItemStack(e.material, e.min + random.nextInt(e.max - e.min + 1));
            }
            return new ItemStack(list.get(0).material);
        }
    }
}
