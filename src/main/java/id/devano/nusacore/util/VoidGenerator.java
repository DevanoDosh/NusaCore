package id.devano.nusacore.util;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * Generator world kosong (void). Kalau waterLevel > minY, world diisi lautan air sampai ketinggian itu
 * (dipakai untuk AcidIsland).
 */
public class VoidGenerator extends ChunkGenerator {
    private final int waterLevel;

    public VoidGenerator() { this(Integer.MIN_VALUE); }

    public VoidGenerator(int waterLevel) { this.waterLevel = waterLevel; }

    @Override
    public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        if (waterLevel == Integer.MIN_VALUE) return;
        int min = info.getMinHeight();
        data.setRegion(0, min, 0, 16, min + 1, 16, Material.BEDROCK);
        data.setRegion(0, min + 1, 0, 16, min + 4, 16, Material.SAND);
        data.setRegion(0, min + 4, 0, 16, waterLevel + 1, 16, Material.WATER);
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return false; }
    @Override public boolean shouldGenerateMobs() { return false; }
    @Override public boolean shouldGenerateStructures() { return false; }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 0.5, 80, 0.5);
    }
}
