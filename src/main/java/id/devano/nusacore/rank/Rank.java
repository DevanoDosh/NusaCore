package id.devano.nusacore.rank;

public enum Rank {
    MEMBER(false, false, false),
    VIP(true, false, false),        // Fly
    LEGEND(true, true, true);       // Fly + Particle + Feed

    public final boolean fly;
    public final boolean particle;
    public final boolean feed;

    Rank(boolean fly, boolean particle, boolean feed) {
        this.fly = fly;
        this.particle = particle;
        this.feed = feed;
    }

    public static Rank parse(String s) {
        try {
            return Rank.valueOf(s.toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }
}
