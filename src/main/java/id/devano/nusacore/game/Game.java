package id.devano.nusacore.game;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.ItemBuilder;
import id.devano.nusacore.util.Msg;
import id.devano.nusacore.util.WorldUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Dasar semua minigame: antrian, hitung mundur, mati, menang, bersih-bersih world. */
public abstract class Game {
    private static int counter = 0;

    protected final NusaCore plugin;
    protected final GameManager manager;
    public final Arena arena;
    public final World world;
    protected GameState state = GameState.WAITING;
    protected final Set<UUID> players = new LinkedHashSet<>(); // semua di game (termasuk penonton)
    protected final Set<UUID> alive = new LinkedHashSet<>();   // belum tereliminasi
    protected final Map<UUID, UUID> lastAttacker = new HashMap<>();
    protected final Map<UUID, Long> lastAttackTime = new HashMap<>();
    protected int countdown;
    protected int seconds; // detik sejak mulai
    private final BukkitTask ticker;
    private boolean stopped = false;

    protected Game(NusaCore plugin, GameManager manager, Arena arena) throws IOException {
        this.plugin = plugin;
        this.manager = manager;
        this.arena = arena;
        this.world = WorldUtil.cloneWorld(arena.template, "nc_" + arena.name.toLowerCase() + "_" + (++counter));
        if (world == null) throw new IOException("Gagal memuat world arena");
        this.ticker = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public GameState state() { return state; }
    public int size() { return players.size(); }
    public boolean has(Player p) { return players.contains(p.getUniqueId()); }
    public boolean isAlive(Player p) { return alive.contains(p.getUniqueId()); }
    public int max() { return arena.maxPlayers(); }
    public boolean canJoin() { return (state == GameState.WAITING || state == GameState.COUNTDOWN) && players.size() < max(); }

    protected List<Player> online() {
        List<Player> list = new ArrayList<>();
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) list.add(p);
        }
        return list;
    }

    protected void broadcast(String msg) { Msg.broadcast(online(), msg); }

    protected void title(String title, String sub) {
        for (Player p : online()) p.sendTitle(Msg.color(title), Msg.color(sub), 5, 30, 10);
    }

    protected void sound(Sound s) {
        for (Player p : online()) p.playSound(p.getLocation(), s, 1f, 1f);
    }

    // ---------------- Join / Leave ----------------

    public boolean join(Player p) {
        if (!canJoin()) return false;
        players.add(p.getUniqueId());
        alive.add(p.getUniqueId());
        Location to = joinLocation(p);
        p.teleport(to);
        plugin.lobby().reset(p);
        p.setGameMode(GameMode.ADVENTURE);
        p.getInventory().setItem(8, new ItemBuilder(Material.BARRIER).name("&c&lKeluar &7(Klik Kanan)").build());
        broadcast("&f" + p.getName() + " &7bergabung &8(&b" + players.size() + "&8/&b" + max() + "&8)");
        if (state == GameState.WAITING && players.size() >= arena.minPlayers) {
            state = GameState.COUNTDOWN;
            countdown = countdownSeconds();
            broadcast("&aPemain cukup! Game mulai dalam &e" + countdown + " &adetik.");
        }
        return true;
    }

    public void leave(Player p, boolean toLobby) {
        UUID id = p.getUniqueId();
        if (!players.remove(id)) return;
        boolean wasAlive = alive.remove(id);
        onLeave(p);
        if (toLobby) plugin.lobby().send(p);
        if (state == GameState.PLAYING) {
            if (wasAlive) broadcast("&f" + p.getName() + " &7keluar dari game.");
            checkWin();
        } else if (state != GameState.ENDING) {
            broadcast("&f" + p.getName() + " &7keluar &8(&b" + players.size() + "&8/&b" + max() + "&8)");
        }
        if (players.isEmpty() && state != GameState.ENDING) stop();
    }

    // ---------------- Loop ----------------

    private void tick() {
        switch (state) {
            case COUNTDOWN -> {
                if (players.size() < arena.minPlayers) {
                    state = GameState.WAITING;
                    broadcast("&cPemain kurang, hitung mundur dibatalkan.");
                    return;
                }
                if (countdown <= 5 || countdown % 10 == 0) {
                    broadcast("&eGame mulai dalam &c" + countdown + " &edetik!");
                    sound(Sound.BLOCK_NOTE_BLOCK_HAT);
                    if (countdown <= 5) title("&e" + countdown, "&7Bersiap...");
                }
                if (--countdown <= 0) {
                    state = GameState.PLAYING;
                    seconds = 0;
                    for (Player p : online()) {
                        p.getInventory().clear();
                        p.setGameMode(GameMode.SURVIVAL);
                    }
                    start();
                    title("&a&lMULAI!", "&7Semoga beruntung");
                    sound(Sound.ENTITY_ENDER_DRAGON_GROWL);
                }
            }
            case PLAYING -> {
                seconds++;
                onTick();
            }
            default -> { }
        }
    }

    // ---------------- Kematian ----------------

    public void recordHit(Player victim, Player attacker) {
        lastAttacker.put(victim.getUniqueId(), attacker.getUniqueId());
        lastAttackTime.put(victim.getUniqueId(), System.currentTimeMillis());
    }

    /** Dipanggil oleh GameListener saat pemain "mati" (damage fatal dibatalkan, jadi tidak ada layar respawn). */
    public void handleDeath(Player p, Player directKiller) {
        Player killer = directKiller;
        if (killer == null) {
            Long t = lastAttackTime.get(p.getUniqueId());
            if (t != null && System.currentTimeMillis() - t < 10000) killer = Bukkit.getPlayer(lastAttacker.get(p.getUniqueId()));
        }
        lastAttacker.remove(p.getUniqueId());
        dropItems(p, killer);
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.setFireTicks(0);
        p.setFallDistance(0);
        broadcast(killer != null && !killer.equals(p)
                ? "&c" + p.getName() + " &7dibunuh oleh &a" + killer.getName()
                : "&c" + p.getName() + " &7mati.");
        if (killer != null && !killer.equals(p)) killer.playSound(killer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
        onDeath(p, killer);
    }

    protected void dropItems(Player p, Player killer) {
        Location at = p.getLocation().getY() < world.getMinHeight() + 5 ? null : p.getLocation();
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null || it.getType() == Material.AIR || !shouldDrop(it)) continue;
            if (at != null) {
                Item drop = world.dropItemNaturally(at, it);
                drop.setPickupDelay(10);
            }
        }
    }

    protected boolean shouldDrop(ItemStack it) { return true; }

    /** Jadikan penonton (tereliminasi). */
    protected void eliminate(Player p) {
        alive.remove(p.getUniqueId());
        p.setGameMode(GameMode.SPECTATOR);
        p.sendTitle(Msg.color("&c&lKAMU KALAH"), Msg.color("&7Ketik /lobby untuk keluar"), 5, 50, 10);
        checkWin();
    }

    // ---------------- Selesai ----------------

    protected void win(String winnerText, List<Player> winners) {
        if (state == GameState.ENDING) return;
        state = GameState.ENDING;
        broadcast("&6&l===========================");
        broadcast("&e&lPEMENANG: " + winnerText);
        broadcast("&6&l===========================");
        for (Player w : winners) w.sendTitle(Msg.color("&6&lMENANG!"), Msg.color("&eSelamat!"), 5, 60, 10);
        sound(Sound.UI_TOAST_CHALLENGE_COMPLETE);
        Bukkit.getScheduler().runTaskLater(plugin, this::stop, 20L * 6);
    }

    /** Kirim semua ke lobby dan hapus world sementara. */
    public void stop() {
        if (stopped) return;
        stopped = true;
        state = GameState.ENDING;
        ticker.cancel();
        for (Player p : online()) {
            manager.untrack(p);
            plugin.lobby().send(p);
        }
        players.clear();
        alive.clear();
        manager.remove(this);
        WorldUtil.unloadAndDelete(world);
    }

    // ---------------- Bagian khusus tiap mode ----------------

    protected abstract int countdownSeconds();
    protected abstract Location joinLocation(Player p);
    protected abstract void start();
    protected abstract void onTick();
    protected abstract void onDeath(Player p, Player killer);
    protected abstract void onLeave(Player p);
    protected abstract void checkWin();
    /** Lokasi untuk pemain yang jatuh ke void sebelum game dimulai. */
    public abstract Location safeLocation(Player p);
}
