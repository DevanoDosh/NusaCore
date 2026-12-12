package id.devano.nusacore.island;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IslandCommand implements CommandExecutor {
    private final NusaCore plugin;
    private final Map<UUID, Long> resetConfirm = new HashMap<>();

    public IslandCommand(NusaCore plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        String sub = args.length > 0 ? args[0].toLowerCase() : "home";
        boolean acid = args.length > 1 ? args[1].equalsIgnoreCase("acid")
                : plugin.islands().isAcidWorld(p.getWorld());

        switch (sub) {
            case "create" -> plugin.islands().create(p, acid);
            case "home", "go" -> plugin.islands().goHome(p, acid);
            case "sethome" -> plugin.islands().setHome(p);
            case "reset" -> {
                Long t = resetConfirm.get(p.getUniqueId());
                if (t != null && System.currentTimeMillis() - t < 15000) {
                    resetConfirm.remove(p.getUniqueId());
                    plugin.islands().reset(p, acid);
                } else {
                    resetConfirm.put(p.getUniqueId(), System.currentTimeMillis());
                    Msg.send(p, "&cYakin reset pulau " + (acid ? "AcidIsland" : "SkyBlock")
                            + "? Semua bangunan hilang! Ketik perintah yang sama lagi dalam 15 detik.");
                }
            }
            default -> Msg.send(p, "&eGunakan: /is <create|home|sethome|reset> [acid]");
        }
        return true;
    }
}
