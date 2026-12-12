package id.devano.nusacore.game;

public enum GameType {
    SKYWARS("SkyWars", "&b"),
    BEDWARS("BedWars", "&c");

    public final String display;
    public final String color;

    GameType(String display, String color) {
        this.display = display;
        this.color = color;
    }
}
