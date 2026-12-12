package id.devano.nusacore;

import id.devano.nusacore.game.GameCommand;
import id.devano.nusacore.game.GameListener;
import id.devano.nusacore.game.GameManager;
import id.devano.nusacore.game.GameType;
import id.devano.nusacore.island.IslandCommand;
import id.devano.nusacore.island.IslandListener;
import id.devano.nusacore.island.IslandManager;
import id.devano.nusacore.lobby.LobbyCommand;
import id.devano.nusacore.lobby.LobbyListener;
import id.devano.nusacore.lobby.LobbyManager;
import id.devano.nusacore.rank.RankCommands;
import id.devano.nusacore.rank.RankListener;
import id.devano.nusacore.rank.RankManager;
import id.devano.nusacore.util.Msg;
import org.bukkit.plugin.java.JavaPlugin;

public final class NusaCore extends JavaPlugin {

    private static NusaCore instance;
    private RankManager rankManager;
    private LobbyManager lobbyManager;
    private IslandManager islandManager;
    private GameManager gameManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        Msg.init(this);

        rankManager = new RankManager(this);
        lobbyManager = new LobbyManager(this);
        islandManager = new IslandManager(this);
        gameManager = new GameManager(this);

        // Rank
        RankCommands rankCommands = new RankCommands(this);
        getCommand("rank").setExecutor(rankCommands);
        getCommand("fly").setExecutor(rankCommands);
        getCommand("feed").setExecutor(rankCommands);
        getServer().getPluginManager().registerEvents(new RankListener(this), this);

        // Lobby
        LobbyCommand lobbyCommand = new LobbyCommand(this);
        getCommand("lobby").setExecutor(lobbyCommand);
        getCommand("setlobby").setExecutor(lobbyCommand);
        getServer().getPluginManager().registerEvents(new LobbyListener(this), this);

        // Island
        getCommand("is").setExecutor(new IslandCommand(this));
        getServer().getPluginManager().registerEvents(new IslandListener(this), this);

        // SkyWars & BedWars
        getCommand("sw").setExecutor(new GameCommand(this, GameType.SKYWARS));
        getCommand("bw").setExecutor(new GameCommand(this, GameType.BEDWARS));
        getServer().getPluginManager().registerEvents(new GameListener(this), this);

        getLogger().info("NusaCore aktif!");
    }

    @Override
    public void onDisable() {
        if (gameManager != null) gameManager.shutdown();
        if (islandManager != null) islandManager.save();
        if (rankManager != null) rankManager.save();
    }

    public static NusaCore get() { return instance; }
    public RankManager ranks() { return rankManager; }
    public LobbyManager lobby() { return lobbyManager; }
    public IslandManager islands() { return islandManager; }
    public GameManager games() { return gameManager; }
}
