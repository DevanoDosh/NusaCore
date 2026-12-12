package id.devano.nusacore.lobby;

import id.devano.nusacore.NusaCore;
import id.devano.nusacore.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LobbyCommand implements CommandExecutor {
    private final NusaCore plugin;

    public LobbyCommand(NusaCore plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        if (cmd.getName().equalsIgnoreCase("setlobby")) {
            plugin.lobby().setSpawn(p.getLocation());
            Msg.send(p, "&aSpawn lobby disimpan.");
            return true;
        }
        if (plugin.games().isInGame(p)) plugin.games().leave(p, false);
        plugin.lobby().send(p);
        Msg.send(p, "&aKembali ke lobby.");
        return true;
    }
}
