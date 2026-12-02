package ir.practice.arena;

import org.bukkit.Location;
import org.bukkit.block.Block;

public record BlockPos(int x, int y, int z) {
    public static BlockPos of(Block block) {
        return new BlockPos(block.getX(), block.getY(), block.getZ());
    }

    public static BlockPos of(Location loc) {
        return new BlockPos(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }
}
