package id.devano.nusacore.game;

import org.bukkit.Color;
import org.bukkit.Material;

public enum TeamColor {
    RED("Merah", "&c", Material.RED_WOOL, Color.RED),
    BLUE("Biru", "&9", Material.BLUE_WOOL, Color.BLUE),
    GREEN("Hijau", "&a", Material.LIME_WOOL, Color.LIME),
    YELLOW("Kuning", "&e", Material.YELLOW_WOOL, Color.YELLOW);

    public final String display;
    public final String chat;
    public final Material wool;
    public final Color armor;

    TeamColor(String display, String chat, Material wool, Color armor) {
        this.display = display;
        this.chat = chat;
        this.wool = wool;
        this.armor = armor;
    }

    public String colored() { return chat + display; }

    public static TeamColor parse(String s) {
        for (TeamColor c : values()) {
            if (c.name().equalsIgnoreCase(s) || c.display.equalsIgnoreCase(s)) return c;
        }
        return null;
    }
}
