package id.devano.nusacore.island;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import id.devano.nusacore.util.VoidGenerator;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * SkyBlock & AcidIsland: satu pulau per pemain per mode, ditempatkan di grid.
 * Data disimpan di islands.yml:  skyblock.<uuid>.index / home,  acid.<uuid>.index / home
 */
public class IslandManager {
    private static final int GRID = 100; // jumlah pulau per baris

    private final NusaCore plugin;
    private final File file;
    private final YamlConfiguration data;
    private World skyWorld;
    private World acidWorld;

    public IslandManager(NusaCore plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "islands.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        Bukkit.getScheduler().runTask(plugin, this::loadWorlds); // tunggu server siap
        startAcidTask();
    }

    private void loadWorlds() {
        skyWorld = create(plugin.getConfig().getString("islands.skyblock-world", "skyblock"), new VoidGenerator());
        acidWorld = create(plugin.getConfig().getString("islands.acid-world", "acidisland"),
                new VoidGenerator(plugin.getConfig().getInt("islands.acid-sea-level", 40)));
    }

    private World create(String name, VoidGenerator gen) {
        World w = new WorldCreator(name).generator(gen).createWorld();
        if (w != null) {
            w.setGameRule(GameRule.DO_MOB_SPAWNING, true);
            w.setGameRule(GameRule.KEEP_INVENTORY, true);
            w.setSpawnLocation(0, 80, 0);
        }
        return w;
    }

    public World world(boolean acid) { return acid ? acidWorld : skyWorld; }

    public boolean isIslandWorld(World w) { return w.equals(skyWorld) || w.equals(acidWorld); }

    public boolean isAcidWorld(World w) { return w.equals(acidWorld); }

    private String key(boolean acid) { return acid ? "acid" : "skyblock"; }

    private int spacing() { return plugin.getConfig().getInt("islands.spacing", 300); }

    public boolean has(UUID id, boolean acid) { return data.contains(key(acid) + "." + id + ".index"); }

    /** Titik tengah pulau berdasarkan index grid. */
    public Location center(int index, boolean acid) {
        int x = (index % GRID) * spacing();
        int z = (index / GRID) * spacing();
        return new Location(world(acid), x + 0.5, plugin.getConfig().getInt("islands.island-y", 70), z + 0.5);
    }

    public int indexOf(UUID id, boolean acid) { return data.getInt(key(acid) + "." + id + ".index", -1); }

    /** Cari pemilik pulau di lokasi tertentu (berdasarkan grid). */
    public int indexAt(Location l) {
        int s = spacing();
        int gx = Math.floorDiv(l.getBlockX() + s / 2, s);
        int gz = Math.floorDiv(l.getBlockZ() + s / 2, s);
        if (gx < 0 || gx >= GRID || gz < 0) return -1;
        return gz * GRID + gx;
    }

    public void create(Player p, boolean acid) {
        if (world(acid) == null) {
            Msg.send(p, "&cWorld pulau belum siap, coba lagi sebentar.");
            return;
        }
        if (has(p.getUniqueId(), acid)) {
            goHome(p, acid);
            return;
        }
        int index = data.getInt(key(acid) + "-next", 0);
        data.set(key(acid) + "-next", index + 1);
        data.set(key(acid) + "." + p.getUniqueId() + ".index", index);
        save();

        Location c = center(index, acid);
        buildIsland(c, acid);
        Location home = c.clone().add(0, 2, 0);
        data.set(key(acid) + "." + p.getUniqueId() + ".home", home.getX() + "," + home.getY() + "," + home.getZ());
        save();

        p.teleport(home); // inventory diatur oleh IslandListener saat ganti world
        Msg.send(p, "&aPulau " + (acid ? "&2AcidIsland" : "&aSkyBlock") + " &akamu sudah dibuat! Selamat bermain.");
        if (acid) Msg.send(p, "&cHati-hati, air di sini asam dan melukai kamu!");
    }

    public void goHome(Player p, boolean acid) {
        if (plugin.games().isInGame(p)) plugin.games().leave(p, false);
        if (!has(p.getUniqueId(), acid)) {
            create(p, acid);
            return;
        }
        String[] h = data.getString(key(acid) + "." + p.getUniqueId() + ".home", "0,80,0").split(",");
        Location home = new Location(world(acid), Double.parseDouble(h[0]), Double.parseDouble(h[1]), Double.parseDouble(h[2]));
        p.teleport(home); // inventory dipulihkan otomatis oleh IslandListener
        Msg.send(p, "&aSelamat datang di pulaumu.");
    }

    // ---------- Inventory terpisah per mode pulau ----------

    public void saveInventory(Player p, boolean acid) {
        String path = "inv." + key(acid) + "." + p.getUniqueId();
        data.set(path + ".items", java.util.Arrays.asList(p.getInventory().getContents()));
        data.set(path + ".level", p.getLevel());
        save();
    }

    public void restoreInventory(Player p, boolean acid) {
        String path = "inv." + key(acid) + "." + p.getUniqueId();
        p.getInventory().clear();
        java.util.List<?> list = data.getList(path + ".items");
        if (list != null) {
            ItemStack[] items = new ItemStack[p.getInventory().getSize()];
            for (int i = 0; i < list.size() && i < items.length; i++) {
                if (list.get(i) instanceof ItemStack it) items[i] = it;
            }
            p.getInventory().setContents(items);
        }
        p.setLevel(data.getInt(path + ".level", 0));
        p.setGameMode(org.bukkit.GameMode.SURVIVAL);
    }

    public void setHome(Player p) {
        boolean acid = isAcidWorld(p.getWorld());
        if (!isIslandWorld(p.getWorld()) || !has(p.getUniqueId(), acid)
                || indexAt(p.getLocation()) != indexOf(p.getUniqueId(), acid)) {
            Msg.send(p, "&cKamu harus berada di pulaumu sendiri.");
            return;
        }
        Location l = p.getLocation();
        data.set(key(acid) + "." + p.getUniqueId() + ".home", l.getX() + "," + l.getY() + "," + l.getZ());
        save();
        Msg.send(p, "&aHome pulau disimpan.");
    }

    public void reset(Player p, boolean acid) {
        if (!has(p.getUniqueId(), acid)) {
            Msg.send(p, "&cKamu belum punya pulau.");
            return;
        }
        int index = indexOf(p.getUniqueId(), acid);
        clearArea(center(index, acid), acid);
        data.set(key(acid) + "." + p.getUniqueId(), null);
        plugin.lobby().send(p);
        data.set("inv." + key(acid) + "." + p.getUniqueId(), null); // hapus setelah teleport (yang menyimpan ulang)
        save();
        Msg.send(p, "&ePulau kamu sudah direset. Pilih mode lagi untuk membuat pulau baru.");
    }

    /** Hapus blok di sekitar pulau lama (radius 60, cukup untuk pulau kecil-menengah). */
    private void clearArea(Location c, boolean acid) {
        World w = c.getWorld();
        int sea = acid ? plugin.getConfig().getInt("islands.acid-sea-level", 40) : Integer.MIN_VALUE;
        int r = 60;
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int y = Math.max(w.getMinHeight(), sea + 1); y < Math.min(w.getMaxHeight(), c.getBlockY() + 60); y++) {
                    Block b = w.getBlockAt(c.getBlockX() + x, y, c.getBlockZ() + z);
                    if (b.getType() != Material.AIR) b.setType(Material.AIR, false);
                }
    }

    /** Pulau awal klasik: bentuk L dari tanah + pohon + peti berisi item awal. */
    private void buildIsland(Location c, boolean acid) {
        World w = c.getWorld();
        int cx = c.getBlockX(), cy = c.getBlockY(), cz = c.getBlockZ();
        for (int x = -1; x <= 4; x++)
            for (int z = -1; z <= 4; z++) {
                if (x > 1 && z > 1) continue; // bentuk L
                for (int y = -2; y <= 0; y++) {
                    Material m = y == 0 ? Material.GRASS_BLOCK : (y == -2 && acid ? Material.SAND : Material.DIRT);
                    w.getBlockAt(cx + x, cy + y, cz + z).setType(m, false);
                }
            }
        w.getBlockAt(cx, cy - 2, cz).setType(Material.BEDROCK, false);
        w.generateTree(new Location(w, cx + 3, cy + 1, cz), TreeType.TREE);

        Block chestBlock = w.getBlockAt(cx, cy + 1, cz + 3);
        chestBlock.setType(Material.CHEST);
        if (chestBlock.getState() instanceof Chest chest) {
            Inventory inv = chest.getBlockInventory();
            inv.addItem(new ItemStack(Material.LAVA_BUCKET), new ItemStack(Material.ICE, 2),
                    new ItemStack(Material.MELON_SLICE), new ItemStack(Material.PUMPKIN_SEEDS),
                    new ItemStack(Material.SUGAR_CANE), new ItemStack(Material.RED_MUSHROOM),
                    new ItemStack(Material.BROWN_MUSHROOM), new ItemStack(Material.BONE_MEAL, 3),
                    new ItemStack(Material.OAK_SAPLING, 2), new ItemStack(Material.CACTUS));
            if (acid) inv.addItem(new ItemStack(Material.WATER_BUCKET));
        }
    }

    /** Air asam: pemain yang menyentuh air di world AcidIsland terkena damage. */
    private void startAcidTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (acidWorld == null) return;
            double dmg = plugin.getConfig().getDouble("islands.acid-damage", 2.0);
            for (Player p : acidWorld.getPlayers()) {
                if (p.isDead() || p.getGameMode().name().equals("CREATIVE") || p.getGameMode().name().equals("SPECTATOR")) continue;
                if (p.hasPotionEffect(PotionEffectType.WATER_BREATHING)) continue;
                Material feet = p.getLocation().getBlock().getType();
                Material head = p.getEyeLocation().getBlock().getType();
                boolean inWater = feet == Material.WATER || head == Material.WATER || p.isInWater();
                boolean rain = acidWorld.hasStorm() && acidWorld.getHighestBlockYAt(p.getLocation()) <= p.getLocation().getBlockY();
                if (inWater || rain) {
                    p.damage(dmg);
                    p.sendActionBar(Msg.color("&c☠ Air asam melukaimu!"));
                }
            }
        }, 40L, 20L);
    }

    public void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Gagal simpan islands.yml: " + e.getMessage());
        }
    }
}
