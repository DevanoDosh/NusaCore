package id.devano.nusacore.rank;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class RankCommands implements CommandExecutor {
    private final NusaCore plugin;

    public RankCommands(NusaCore plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        switch (cmd.getName().toLowerCase()) {
            case "rank" -> rank(sender, args);
            case "fly" -> fly(sender);
            case "feed" -> feed(sender);
        }
        return true;
    }

    private void rank(CommandSender sender, String[] args) {
        if (args.length >= 2 && args[0].equalsIgnoreCase("info")) {
            OfflinePlayer t = Bukkit.getOfflinePlayer(args[1]);
            Msg.send(sender, "Rank &f" + args[1] + "&7: &e" + plugin.ranks().get(t.getUniqueId()).name());
            return;
        }
        if (!sender.hasPermission("nusacore.admin")) {
            Msg.send(sender, "&cKamu tidak punya izin.");
            return;
        }
        if (args.length < 3 || !args[0].equalsIgnoreCase("set")) {
            Msg.send(sender, "&eGunakan: /rank set <pemain> <member|vip|legend> &7atau &e/rank info <pemain>");
            return;
        }
        Rank r = Rank.parse(args[2]);
        if (r == null) {
            Msg.send(sender, "&cRank tidak dikenal. Pilih: member, vip, legend");
            return;
        }
        OfflinePlayer t = Bukkit.getOfflinePlayer(args[1]);
        plugin.ranks().set(t.getUniqueId(), r);
        Msg.send(sender, "&aRank &f" + args[1] + " &adiubah menjadi &e" + r.name());
        if (t.getPlayer() != null) Msg.send(t.getPlayer(), "&aRank kamu sekarang &e" + r.name() + "&a!");
    }

    private void fly(CommandSender sender) {
        if (!(sender instanceof Player p)) return;
        Rank r = plugin.ranks().get(p.getUniqueId());
        if (!r.fly && !p.isOp()) {
            Msg.send(p, "&cFly hanya untuk rank &aVIP &cdan &6LEGEND&c.");
            return;
        }
        if (!plugin.ranks().flyAllowedIn(p) && !p.isOp()) {
            Msg.send(p, "&cFly tidak bisa dipakai di world ini.");
            return;
        }
        boolean on = !p.getAllowFlight();
        p.setAllowFlight(on);
        if (!on) p.setFlying(false);
        Msg.send(p, on ? "&aFly aktif." : "&cFly nonaktif.");
    }

    private void feed(CommandSender sender) {
        if (!(sender instanceof Player p)) return;
        if (!plugin.ranks().get(p.getUniqueId()).feed && !p.isOp()) {
            Msg.send(p, "&cFeed hanya untuk rank &6LEGEND&c.");
            return;
        }
        if (plugin.games().isInGame(p)) {
            Msg.send(p, "&cTidak bisa dipakai saat minigame.");
            return;
        }
        p.setFoodLevel(20);
        p.setSaturation(20f);
        Msg.send(p, "&aKamu sudah kenyang!");
    }
}
