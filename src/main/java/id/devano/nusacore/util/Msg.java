package id.devano.nusacore.util;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

/** Helper pesan berwarna (kode &). */
public final class Msg {
    private static String prefix = "";

    private Msg() {}

    public static void init(JavaPlugin plugin) {
        prefix = color(plugin.getConfig().getString("prefix", "&b&lNusa &8» &7"));
    }

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s);
    }

    public static void send(CommandSender to, String msg) {
        to.sendMessage(prefix + color(msg));
    }

    public static void broadcast(Iterable<? extends CommandSender> to, String msg) {
        for (CommandSender s : to) send(s, msg);
    }

    public static void all(String msg) {
        broadcast(Bukkit.getOnlinePlayers(), msg);
    }
}
