package id.devano.nusacore.game;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Data arena (disimpan di arenas.yml). Semua lokasi relatif (tanpa nama world)
 * karena setiap game memakai salinan baru dari world template.
 */
public class Arena {
    public final String name;
    public final GameType type;
    public String template;
    public int minPlayers = 2;
    public int teamSize = 1;          // BedWars: pemain per tim
    public String waitLoc;            // titik tunggu (BedWars)
    public final List<String> spawns = new ArrayList<>();   // SkyWars
    public final Map<TeamColor, String> teamSpawn = new EnumMap<>(TeamColor.class);
    public final Map<TeamColor, String> teamBed = new EnumMap<>(TeamColor.class);
    public final Map<TeamColor, String> teamGen = new EnumMap<>(TeamColor.class);
    public final List<String> diamonds = new ArrayList<>();
    public final List<String> emeralds = new ArrayList<>();
    public final List<String> shops = new ArrayList<>();

    public Arena(String name, GameType type, String template) {
        this.name = name;
        this.type = type;
        this.template = template;
    }

    /** Tim BedWars yang sudah lengkap (punya spawn + kasur). */
    public List<TeamColor> readyTeams() {
        List<TeamColor> list = new ArrayList<>();
        for (TeamColor c : TeamColor.values()) {
            if (teamSpawn.containsKey(c) && teamBed.containsKey(c)) list.add(c);
        }
        return list;
    }

    public int maxPlayers() {
        return type == GameType.SKYWARS ? spawns.size() : readyTeams().size() * teamSize;
    }

    public boolean isReady() {
        return type == GameType.SKYWARS ? spawns.size() >= 2 : readyTeams().size() >= 2;
    }

    public void save(ConfigurationSection s) {
        s.set("type", type.name());
        s.set("template", template);
        s.set("min", minPlayers);
        s.set("team-size", teamSize);
        s.set("wait", waitLoc);
        s.set("spawns", spawns);
        s.set("teams", null);
        for (TeamColor c : TeamColor.values()) {
            String p = "teams." + c.name();
            if (teamSpawn.containsKey(c)) s.set(p + ".spawn", teamSpawn.get(c));
            if (teamBed.containsKey(c)) s.set(p + ".bed", teamBed.get(c));
            if (teamGen.containsKey(c)) s.set(p + ".gen", teamGen.get(c));
        }
        s.set("diamonds", diamonds);
        s.set("emeralds", emeralds);
        s.set("shops", shops);
    }

    public static Arena load(String name, ConfigurationSection s) {
        Arena a = new Arena(name, GameType.valueOf(s.getString("type", "SKYWARS")), s.getString("template"));
        a.minPlayers = s.getInt("min", 2);
        a.teamSize = s.getInt("team-size", 1);
        a.waitLoc = s.getString("wait");
        a.spawns.addAll(s.getStringList("spawns"));
        ConfigurationSection teams = s.getConfigurationSection("teams");
        if (teams != null) {
            for (String key : teams.getKeys(false)) {
                TeamColor c = TeamColor.parse(key);
                if (c == null) continue;
                String sp = teams.getString(key + ".spawn");
                String bed = teams.getString(key + ".bed");
                String gen = teams.getString(key + ".gen");
                if (sp != null) a.teamSpawn.put(c, sp);
                if (bed != null) a.teamBed.put(c, bed);
                if (gen != null) a.teamGen.put(c, gen);
            }
        }
        a.diamonds.addAll(s.getStringList("diamonds"));
        a.emeralds.addAll(s.getStringList("emeralds"));
        a.shops.addAll(s.getStringList("shops"));
        return a;
    }
}
