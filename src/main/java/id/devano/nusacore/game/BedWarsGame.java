package id.devano.nusacore.game;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.LocUtil;
import id.devano.nusacore.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.util.Vector;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** BedWars: lindungi kasur tim, hancurkan kasur lawan, tim terakhir menang. */
public class BedWarsGame extends Game {

    public static class Team {
        public final TeamColor color;
        public final Set<UUID> members = new LinkedHashSet<>();
        public boolean bedAlive = true;
        Team(TeamColor color) { this.color = color; }
    }

    private final Map<TeamColor, Team> teams = new EnumMap<>(TeamColor.class);
    private final Set<Long> placedBlocks = new HashSet<>();
    private final Map<UUID, Material[]> boughtArmor = new java.util.HashMap<>(); // armor tetap setelah respawn

    public BedWarsGame(NusaCore plugin, GameManager manager, Arena arena) throws IOException {
        super(plugin, manager, arena);
        for (TeamColor c : arena.readyTeams()) teams.put(c, new Team(c));
    }

    // ---------------- Helper ----------------

    public Team teamOf(Player p) {
        for (Team t : teams.values()) if (t.members.contains(p.getUniqueId())) return t;
        return null;
    }

    private Location teamSpawn(TeamColor c) { return LocUtil.center(LocUtil.fromRel(arena.teamSpawn.get(c), world)); }

    private Location waitLocation() {
        return arena.waitLoc != null ? LocUtil.fromRel(arena.waitLoc, world) : world.getSpawnLocation();
    }

    private static long key(Block b) {
        return ((long) (b.getX() & 0x3FFFFFF) << 38) | ((long) (b.getZ() & 0x3FFFFFF) << 12) | (b.getY() & 0xFFF);
    }

    // ---------------- Alur game ----------------

    @Override
    protected int countdownSeconds() { return plugin.getConfig().getInt("bedwars.countdown", 20); }

    @Override
    protected Location joinLocation(Player p) {
        Team best = null;
        for (Team t : teams.values()) {
            if (t.members.size() >= arena.teamSize) continue;
            if (best == null || t.members.size() < best.members.size()) best = t;
        }
        if (best != null) {
            best.members.add(p.getUniqueId());
            Bukkit.getScheduler().runTask(plugin, () -> Msg.send(p, "&7Kamu masuk tim " + teamOf(p).color.colored()));
        }
        return waitLocation();
    }

    @Override
    public Location safeLocation(Player p) {
        Team t = teamOf(p);
        return state == GameState.PLAYING && t != null ? teamSpawn(t.color) : waitLocation();
    }

    @Override
    protected void start() {
        for (Team t : teams.values()) {
            if (t.members.isEmpty()) {
                t.bedAlive = false;
                breakBed(t.color); // tim kosong: kasur dihapus
            }
        }
        for (Player p : online()) {
            Team t = teamOf(p);
            if (t == null) continue;
            p.teleport(teamSpawn(t.color));
            giveKit(p, t);
        }
        for (String s : arena.shops) {
            Location l = LocUtil.center(LocUtil.fromRel(s, world));
            world.spawn(l, Villager.class, v -> {
                v.setAI(false);
                v.setInvulnerable(true);
                v.setSilent(true);
                v.setCollidable(false);
                v.setCustomName(Msg.color("&e&lTOKO &7(Klik Kanan)"));
                v.setCustomNameVisible(true);
            });
        }
        broadcast("&aLindungi kasurmu dan hancurkan kasur lawan! Beli item di villager &eTOKO&a.");
    }

    public void giveKit(Player p, Team t) {
        p.getInventory().clear();
        p.getInventory().addItem(new ItemStack(Material.WOODEN_SWORD));
        p.getInventory().setHelmet(leather(Material.LEATHER_HELMET, t));
        p.getInventory().setChestplate(leather(Material.LEATHER_CHESTPLATE, t));
        p.getInventory().setLeggings(leather(Material.LEATHER_LEGGINGS, t));
        p.getInventory().setBoots(leather(Material.LEATHER_BOOTS, t));
        Material[] bought = boughtArmor.get(p.getUniqueId());
        if (bought != null) {
            p.getInventory().setLeggings(new ItemStack(bought[0]));
            p.getInventory().setBoots(new ItemStack(bought[1]));
        }
    }

    public void setArmor(Player p, Material legs, Material boots) {
        boughtArmor.put(p.getUniqueId(), new Material[]{legs, boots});
        p.getInventory().setLeggings(new ItemStack(legs));
        p.getInventory().setBoots(new ItemStack(boots));
    }

    private ItemStack leather(Material m, Team t) {
        ItemStack it = new ItemStack(m);
        LeatherArmorMeta meta = (LeatherArmorMeta) it.getItemMeta();
        meta.setColor(t.color.armor);
        meta.setUnbreakable(true);
        it.setItemMeta(meta);
        return it;
    }

    @Override
    protected void onTick() {
        int iron = plugin.getConfig().getInt("bedwars.iron-interval", 1);
        int gold = plugin.getConfig().getInt("bedwars.gold-interval", 8);
        int diamond = plugin.getConfig().getInt("bedwars.diamond-interval", 30);
        int emerald = plugin.getConfig().getInt("bedwars.emerald-interval", 60);

        for (Team t : teams.values()) {
            String g = arena.teamGen.get(t.color);
            if (g == null || t.members.isEmpty()) continue;
            Location l = LocUtil.center(LocUtil.fromRel(g, world));
            if (seconds % iron == 0) drop(l, Material.IRON_INGOT);
            if (seconds % gold == 0) drop(l, Material.GOLD_INGOT);
        }
        if (seconds % diamond == 0) for (String s : arena.diamonds) drop(LocUtil.center(LocUtil.fromRel(s, world)), Material.DIAMOND);
        if (seconds % emerald == 0) for (String s : arena.emeralds) drop(LocUtil.center(LocUtil.fromRel(s, world)), Material.EMERALD);

        if (seconds == 30 * 60) {
            broadcast("&c&lSemua kasur hancur! (batas waktu 30 menit)");
            for (Team t : teams.values()) {
                t.bedAlive = false;
                breakBed(t.color);
            }
        }
    }

    private void drop(Location l, Material m) {
        // batasi tumpukan item supaya tidak lag
        int nearby = 0;
        for (Item it : l.getNearbyEntitiesByType(Item.class, 1.5)) nearby += it.getItemStack().getAmount();
        if (nearby >= 48) return;
        Item item = world.dropItem(l.clone().add(0, 0.5, 0), new ItemStack(m));
        item.setVelocity(new Vector(0, 0, 0));
    }

    // ---------------- Blok & kasur ----------------

    public void onPlace(Block b) { placedBlocks.add(key(b)); }

    public boolean wasPlaced(Block b) { return placedBlocks.contains(key(b)); }

    public void forgetPlaced(Block b) { placedBlocks.remove(key(b)); }

    /** @return true kalau boleh dihancurkan */
    public boolean onBreak(Player p, Block b) {
        if (Tag.BEDS.isTagged(b.getType())) {
            Team owner = bedOwner(b);
            if (owner == null) return false;
            Team mine = teamOf(p);
            if (owner == mine) {
                Msg.send(p, "&cKamu tidak bisa menghancurkan kasurmu sendiri!");
                return false;
            }
            owner.bedAlive = false;
            broadcast("&f&lKASUR HANCUR! &7Kasur tim " + owner.color.colored() + " &7dihancurkan oleh &f" + p.getName());
            sound(Sound.ENTITY_ENDER_DRAGON_GROWL);
            for (UUID id : owner.members) {
                Player m = Bukkit.getPlayer(id);
                if (m != null) m.sendTitle(Msg.color("&c&lKASURMU HANCUR!"), Msg.color("&7Kamu tidak akan respawn lagi"), 5, 50, 10);
            }
            return true;
        }
        if (!placedBlocks.remove(key(b))) {
            p.sendActionBar(Msg.color("&cKamu hanya bisa menghancurkan blok yang dipasang pemain."));
            return false;
        }
        return true;
    }

    private Team bedOwner(Block b) {
        for (Team t : teams.values()) {
            Location bed = LocUtil.fromRel(arena.teamBed.get(t.color), world);
            if (bed.distanceSquared(b.getLocation().add(0.5, 0, 0.5)) <= 6.25) return t; // radius 2.5 blok
        }
        return null;
    }

    private void breakBed(TeamColor c) {
        Location bed = LocUtil.fromRel(arena.teamBed.get(c), world);
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = -2; dz <= 2; dz++) {
                    Block b = bed.clone().add(dx, dy, dz).getBlock();
                    if (Tag.BEDS.isTagged(b.getType())) b.setType(Material.AIR, false);
                }
    }

    public boolean sameTeam(Player a, Player b) {
        Team t = teamOf(a);
        return t != null && t == teamOf(b);
    }

    // ---------------- Mati / respawn ----------------

    @Override
    protected boolean shouldDrop(ItemStack it) { return false; } // resource diberikan ke pembunuh

    @Override
    protected void dropItems(Player p, Player killer) {
        List<ItemStack> loot = new ArrayList<>();
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null) continue;
            Material m = it.getType();
            if (m == Material.IRON_INGOT || m == Material.GOLD_INGOT || m == Material.DIAMOND || m == Material.EMERALD) loot.add(it);
        }
        if (killer != null && !killer.equals(p) && !loot.isEmpty()) {
            killer.getInventory().addItem(loot.toArray(new ItemStack[0]));
            Msg.send(killer, "&7Kamu mendapat resource dari &f" + p.getName());
        }
    }

    @Override
    protected void onDeath(Player p, Player killer) {
        Team t = teamOf(p);
        if (t == null) {
            eliminate(p);
            return;
        }
        p.setGameMode(GameMode.SPECTATOR);
        p.teleport(teamSpawn(t.color).add(0, 8, 0));
        if (t.bedAlive) {
            int secs = plugin.getConfig().getInt("bedwars.respawn-seconds", 5);
            p.sendTitle(Msg.color("&c&lKAMU MATI"), Msg.color("&eRespawn dalam " + secs + " detik"), 5, 40, 10);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (state != GameState.PLAYING || !players.contains(p.getUniqueId()) || !p.isOnline()) return;
                p.teleport(teamSpawn(t.color));
                p.setGameMode(GameMode.SURVIVAL);
                giveKit(p, t);
                Msg.send(p, "&aKamu respawn!");
            }, 20L * secs);
        } else {
            broadcast("&c&lFINAL KILL! &f" + p.getName() + " &7tereliminasi.");
            eliminate(p);
        }
    }

    @Override
    protected void onLeave(Player p) {
        Team t = teamOf(p);
        if (t != null) t.members.remove(p.getUniqueId());
    }

    @Override
    protected void checkWin() {
        if (state != GameState.PLAYING) return;
        List<Team> standing = new ArrayList<>();
        for (Team t : teams.values()) {
            for (UUID id : t.members) {
                if (alive.contains(id)) {
                    standing.add(t);
                    break;
                }
            }
        }
        if (standing.size() > 1) return;
        List<Player> winners = new ArrayList<>();
        if (standing.isEmpty()) {
            win("&7Tidak ada", winners);
            return;
        }
        Team w = standing.get(0);
        for (UUID id : w.members) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) winners.add(p);
        }
        win("Tim " + w.color.colored(), winners);
    }
}
