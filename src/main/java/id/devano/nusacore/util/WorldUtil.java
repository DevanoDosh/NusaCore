package id.devano.nusacore.util;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.WorldCreator;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Stream;

/** Salin world template menjadi world arena sementara, lalu hapus setelah game selesai. */
public final class WorldUtil {
    private static final Set<String> SKIP = Set.of("uid.dat", "session.lock");

    private WorldUtil() {}

    public static World cloneWorld(String template, String target) throws IOException {
        World loaded = Bukkit.getWorld(template);
        if (loaded != null) loaded.save();

        Path src = new File(Bukkit.getWorldContainer(), template).toPath();
        Path dst = new File(Bukkit.getWorldContainer(), target).toPath();
        if (!Files.isDirectory(src)) throw new IOException("World template '" + template + "' tidak ditemukan");
        if (Files.exists(dst)) deleteFolder(dst);

        try (Stream<Path> walk = Files.walk(src)) {
            for (Path p : (Iterable<Path>) walk::iterator) {
                if (SKIP.contains(p.getFileName().toString())) continue;
                Path out = dst.resolve(src.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(out);
                else Files.copy(p, out, StandardCopyOption.REPLACE_EXISTING);
            }
        }

        World world = new WorldCreator(target).generator(new VoidGenerator()).createWorld();
        if (world != null) {
            world.setAutoSave(false);
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
            world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
            world.setGameRule(GameRule.KEEP_INVENTORY, false);
            world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
            world.setTime(6000);
        }
        return world;
    }

    public static void unloadAndDelete(World world) {
        if (world == null) return;
        Path folder = world.getWorldFolder().toPath();
        Bukkit.unloadWorld(world, false);
        try {
            deleteFolder(folder);
        } catch (IOException e) {
            Bukkit.getLogger().warning("Gagal hapus world " + folder + ": " + e.getMessage());
        }
    }

    private static void deleteFolder(Path folder) throws IOException {
        if (!Files.exists(folder)) return;
        try (Stream<Path> walk = Files.walk(folder)) {
            for (Path p : (Iterable<Path>) walk.sorted(Comparator.reverseOrder())::iterator) {
                Files.deleteIfExists(p);
            }
        }
    }
}
