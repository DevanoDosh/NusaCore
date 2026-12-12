package id.devano.nusacore.game;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.LocUtil;
import id.devano.nusacore.util.Msg;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /sw dan /bw: perintah pemain + perintah setup arena untuk admin. */
public class GameCommand implements CommandExecutor {
    private final NusaCore plugin;
    private final GameType type;

    public GameCommand(NusaCore plugin, GameType type) {
        this.plugin = plugin;
        this.type = type;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        String sub = args.length > 0 ? args[0].toLowerCase() : "join";

        switch (sub) {
            case "join" -> {
                if (args.length > 1) {
                    Arena a = plugin.games().arena(args[1]);
                    if (a == null || a.type != type) Msg.send(p, "&cArena tidak ditemukan.");
                    else plugin.games().join(p, a);
                } else {
                    plugin.games().joinAny(p, type);
                }
                return true;
            }
            case "leave" -> {
                plugin.games().leave(p, true);
                return true;
            }
            case "list" -> {
                Msg.send(p, type.color + "&lArena " + type.display + ":");
                for (Arena a : plugin.games().arenas()) {
                    if (a.type != type) continue;
                    p.sendMessage(Msg.color(" &8- &f" + a.name + " &7(template: " + a.template + ", maks "
                            + a.maxPlayers() + ") " + (a.isReady() ? "&aSIAP" : "&cBELUM SIAP")));
                }
                return true;
            }
            default -> { }
        }

        // ---------- Perintah admin ----------
        if (!p.hasPermission("nusacore.admin")) {
            help(p);
            return true;
        }
        if (sub.equals("create")) {
            if (args.length < 2) {
                Msg.send(p, "&eGunakan: /" + label + " create <nama>" + (type == GameType.BEDWARS ? " [pemain per tim]" : ""));
                return true;
            }
            if (plugin.games().arena(args[1]) != null) {
                Msg.send(p, "&cArena dengan nama itu sudah ada.");
                return true;
            }
            Arena a = plugin.games().createArena(args[1], type, p.getWorld().getName());
            if (type == GameType.BEDWARS && args.length > 2) a.teamSize = parseInt(args[2], 1);
            plugin.games().saveArena(a);
            Msg.send(p, "&aArena &f" + a.name + " &adibuat dengan template world &f" + a.template + "&a.");
            Msg.send(p, type == GameType.SKYWARS
                    ? "&7Lanjut: berdiri di tiap pulau lalu &e/sw addspawn " + a.name
                    : "&7Lanjut: &e/bw setspawn, setbed, setgen &7untuk tiap tim, lalu &e/bw addshop, adddiamond, addemerald");
            return true;
        }

        if (args.length < 2) {
            help(p);
            return true;
        }
        Arena a = plugin.games().arena(args[1]);
        if (a == null || a.type != type) {
            Msg.send(p, "&cArena tidak ditemukan.");
            return true;
        }
        if (!p.getWorld().getName().equals(a.template)) {
            Msg.send(p, "&cKamu harus berada di world template &f" + a.template + "&c.");
            return true;
        }
        Location here = p.getLocation();
        String rel = LocUtil.toRel(here);

        switch (sub) {
            case "setmin" -> {
                a.minPlayers = Math.max(1, parseInt(args.length > 2 ? args[2] : "2", 2));
                Msg.send(p, "&aMinimal pemain: " + a.minPlayers);
            }
            case "setwait" -> {
                a.waitLoc = rel;
                Msg.send(p, "&aTitik tunggu disimpan.");
            }
            case "addspawn" -> {
                a.spawns.add(rel);
                Msg.send(p, "&aSpawn #" + a.spawns.size() + " ditambahkan.");
            }
            case "setspawn", "setbed", "setgen" -> {
                TeamColor c = args.length > 2 ? TeamColor.parse(args[2]) : null;
                if (c == null) {
                    Msg.send(p, "&eGunakan: /bw " + sub + " " + a.name + " <red|blue|green|yellow>");
                    return true;
                }
                if (sub.equals("setspawn")) a.teamSpawn.put(c, rel);
                if (sub.equals("setgen")) a.teamGen.put(c, rel);
                if (sub.equals("setbed")) {
                    Block target = p.getTargetBlockExact(6);
                    if (target == null || !Tag.BEDS.isTagged(target.getType())) {
                        Msg.send(p, "&cLihat (arahkan crosshair) ke kasur tim itu dulu.");
                        return true;
                    }
                    a.teamBed.put(c, LocUtil.toRel(target.getLocation().add(0.5, 0, 0.5)));
                }
                Msg.send(p, "&a" + sub + " untuk tim " + c.colored() + " &adisimpan.");
            }
            case "adddiamond" -> {
                a.diamonds.add(rel);
                Msg.send(p, "&bGenerator berlian ditambahkan.");
            }
            case "addemerald" -> {
                a.emeralds.add(rel);
                Msg.send(p, "&2Generator emerald ditambahkan.");
            }
            case "addshop" -> {
                a.shops.add(rel);
                Msg.send(p, "&eLokasi villager toko ditambahkan.");
            }
            default -> {
                help(p);
                return true;
            }
        }
        plugin.games().saveArena(a);
        Msg.send(p, a.isReady() ? "&aArena sudah SIAP dimainkan." : "&7Arena belum siap, lengkapi setup-nya.");
        return true;
    }

    private int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private void help(Player p) {
        String c = type == GameType.SKYWARS ? "/sw" : "/bw";
        Msg.send(p, type.color + "&l" + type.display + " &7- perintah:");
        p.sendMessage(Msg.color(" &e" + c + " join [arena] &7- gabung game"));
        p.sendMessage(Msg.color(" &e" + c + " leave &7- keluar"));
        p.sendMessage(Msg.color(" &e" + c + " list &7- daftar arena"));
        if (!p.hasPermission("nusacore.admin")) return;
        p.sendMessage(Msg.color(" &c[Admin] &e" + c + " create <nama>" + (type == GameType.BEDWARS ? " [pemain/tim]" : "")));
        p.sendMessage(Msg.color(" &c[Admin] &e" + c + " setmin <arena> <jumlah>"));
        if (type == GameType.SKYWARS) {
            p.sendMessage(Msg.color(" &c[Admin] &e/sw addspawn <arena>"));
        } else {
            p.sendMessage(Msg.color(" &c[Admin] &e/bw setwait <arena>"));
            p.sendMessage(Msg.color(" &c[Admin] &e/bw setspawn|setbed|setgen <arena> <warna>"));
            p.sendMessage(Msg.color(" &c[Admin] &e/bw adddiamond|addemerald|addshop <arena>"));
        }
    }
}
