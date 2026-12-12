package id.devano.nusacore.lobby;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

public class LobbyManager {
    public static final int SLOT_SKYBLOCK = 10;
    public static final int SLOT_ACID = 12;
    public static final int SLOT_SKYWARS = 14;
    public static final int SLOT_BEDWARS = 16;

    private final NusaCore plugin;

    public LobbyManager(NusaCore plugin) { this.plugin = plugin; }

    public World world() {
        World w = Bukkit.getWorld(plugin.getConfig().getString("lobby.world", "world"));
        return w != null ? w : Bukkit.getWorlds().get(0);
    }

    public boolean isLobby(World w) { return w.equals(world()); }

    public Location spawn() {
        String s = plugin.getConfig().getString("lobby.spawn");
        if (s == null) return world().getSpawnLocation();
        String[] p = s.split(",");
        World w = Bukkit.getWorld(p[0]);
        if (w == null) return world().getSpawnLocation();
        return new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]),
                Float.parseFloat(p[4]), Float.parseFloat(p[5]));
    }

    public void setSpawn(Location l) {
        plugin.getConfig().set("lobby.world", l.getWorld().getName());
        plugin.getConfig().set("lobby.spawn", l.getWorld().getName() + "," + l.getX() + "," + l.getY() + ","
                + l.getZ() + "," + l.getYaw() + "," + l.getPitch());
        plugin.saveConfig();
    }

    /** Kirim pemain ke lobby dengan kondisi bersih. */
    public void send(Player p) {
        // Teleport DULU, supaya inventory pulau sempat disimpan (lihat IslandListener.onTeleport)
        p.teleport(spawn());
        reset(p);
        giveItems(p);
    }

    public void reset(Player p) {
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
        p.setGameMode(GameMode.SURVIVAL);
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.setFireTicks(0);
        p.setExp(0);
        p.setLevel(0);
        for (PotionEffect e : p.getActivePotionEffects()) p.removePotionEffect(e.getType());
        p.setAllowFlight(false);
        p.setFlying(false);
    }

    public void giveItems(Player p) {
        if (plugin.getConfig().getBoolean("lobby.give-compass", true)) {
            p.getInventory().setItem(4, compass());
        }
    }

    public ItemStack compass() {
        return new ItemBuilder(Material.COMPASS).name("&b&lPilih Mode &7(Klik Kanan)").build();
    }

    public void openSelector(Player p) {
        Inventory inv = Bukkit.createInventory(new SelectorHolder(), 27, "Pilih Mode Game");
        ItemStack glass = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        for (int i = 0; i < 27; i++) inv.setItem(i, glass);
        inv.setItem(SLOT_SKYBLOCK, new ItemBuilder(Material.GRASS_BLOCK).name("&a&lSkyBlock")
                .lore("&7Bangun pulaumu sendiri di langit.", "", "&eKlik untuk main").build());
        inv.setItem(SLOT_ACID, new ItemBuilder(Material.SLIME_BALL).name("&2&lAcidIsland")
                .lore("&7Pulau di tengah lautan asam.", "&cAir melukai kamu!", "", "&eKlik untuk main").build());
        inv.setItem(SLOT_SKYWARS, new ItemBuilder(Material.BOW).name("&b&lSkyWars")
                .lore("&7Bertarung di pulau melayang.", "&7Yang terakhir hidup menang.",
                        "", "&7Pemain: &f" + plugin.games().playerCount(id.devano.nusacore.game.GameType.SKYWARS),
                        "&eKlik untuk gabung").build());
        inv.setItem(SLOT_BEDWARS, new ItemBuilder(Material.RED_BED).name("&c&lBedWars")
                .lore("&7Lindungi kasurmu, hancurkan", "&7kasur tim lain.",
                        "", "&7Pemain: &f" + plugin.games().playerCount(id.devano.nusacore.game.GameType.BEDWARS),
                        "&eKlik untuk gabung").build());
        p.openInventory(inv);
    }

    /** Penanda inventory GUI pemilih mode. */
    public static class SelectorHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() { return null; }
    }
}
