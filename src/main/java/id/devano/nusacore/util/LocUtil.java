package id.devano.nusacore.util;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Locale;

/** Simpan lokasi tanpa nama world ("x,y,z,yaw,pitch") supaya bisa dipakai di salinan world arena. */
public final class LocUtil {
    private LocUtil() {}

    public static String toRel(Location l) {
        return String.format(Locale.US, "%.2f,%.2f,%.2f,%.1f,%.1f",
                l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch());
    }

    public static Location fromRel(String s, World world) {
        if (s == null) return null;
        String[] p = s.split(",");
        Location l = new Location(world, Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]));
        if (p.length >= 5) {
            l.setYaw(Float.parseFloat(p[3]));
            l.setPitch(Float.parseFloat(p[4]));
        }
        return l;
    }

    /** Lokasi blok + tengah, berguna untuk spawn. */
    public static Location center(Location l) {
        return new Location(l.getWorld(), l.getBlockX() + 0.5, l.getY(), l.getBlockZ() + 0.5, l.getYaw(), l.getPitch());
    }
}
